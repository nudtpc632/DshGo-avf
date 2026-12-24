package io.github.ccch1mneyyy.dsh_app.runtime.avf

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/**
 * The AVF guest bundle (runtime/build-vm-image.sh → runtime/out-vm/):
 * a read-only ext4 root disk, the bundled X-Kernel, the `vm run` config and
 * vm-manifest.json. Installed under filesDir/runtime-avf/.
 *
 * xkernel variant: the guest kernel ships in the APK (X-Kernel), not the
 * device's virt APEX; both the rootfs and the kernel are SHA-256 verified
 * against the manifest before the atomic swap.
 */
class AvfImage(private val context: Context) {
    val baseDir = File(context.filesDir, "runtime-avf")
    val rootfs = File(baseDir, "rootfs.ext4")
    val kernel = File(baseDir, KERNEL_ASSET)
    val configFile = File(baseDir, "vm-config.json")
    val manifestFile = File(baseDir, "vm-manifest.json")
    private val versionFile = File(baseDir, "image.version")

    fun installedVersion(): String? =
        if (rootfs.isFile && kernel.isFile && configFile.isFile && versionFile.isFile) {
            versionFile.readText().trim().ifEmpty { null }
        } else {
            null
        }

    fun manifest(): JSONObject? = try {
        if (manifestFile.isFile) JSONObject(manifestFile.readText()) else null
    } catch (_: Exception) {
        null
    }

    fun isCurrent(bundledVersion: String): Boolean = installedVersion() == bundledVersion

    /**
     * Copies the bundled image from assets/runtime-avf/ into app storage and
     * writes vm-config.json against the installed paths. [onProgress] gets
     * (bytesCopied, total) for the rootfs.
     */
    fun install(onProgress: (Long, Long) -> Unit) {
        val assets = context.assets
        val names = assets.list(ASSET_DIR) ?: throw IOException("no bundled VM image")
        val manifestText = assets.open("$ASSET_DIR/vm-manifest.json").bufferedReader().use { it.readText() }
        val manifest = JSONObject(manifestText)
        val version = manifest.getString("runtimeVersion")
        val rootfsAsset = manifest.getString("rootfs")
        require(rootfsAsset in names) { "manifest rootfs missing from assets" }
        val expectedSha = manifest.getString("rootfsSha256")
        val expectedBytes = manifest.getLong("rootfsBytes")

        val kernelInfo = manifest.optJSONObject("kernel")
            ?: throw IOException("manifest kernel missing (rebuild runtime/out-vm)")
        val kernelAsset = kernelInfo.getString("file")
        require(kernelAsset in names) { "manifest kernel missing from assets" }

        baseDir.mkdirs()
        val staging = File(baseDir, "staging").apply { deleteRecursively(); mkdirs() }
        try {
            copyAsset(
                "$ASSET_DIR/$rootfsAsset",
                File(staging, "rootfs.ext4"),
                expectedSha,
                expectedBytes,
                onProgress,
            )
            copyAsset(
                "$ASSET_DIR/$kernelAsset",
                File(staging, KERNEL_ASSET),
                kernelInfo.getString("sha256"),
                kernelInfo.getLong("bytes"),
            )
        } catch (e: Exception) {
            staging.deleteRecursively()
            throw e
        }

        val config = JSONObject()
        config.put("kernel", File(baseDir, KERNEL_ASSET).absolutePath)
        config.put("params", manifest.getJSONObject("boot").getString("params"))
        config.put("memory_mib", manifest.getJSONObject("boot").getInt("memoryMib"))
        config.put("platform_version", "1.0")
        // X-Kernel attaches the ext4 rootfs as a raw image disk (no GPT parser);
        // same shape as runtime/out-vm/vm-config.json.
        val disk = JSONObject()
        disk.put("image", File(baseDir, "rootfs.ext4").absolutePath)
        disk.put("writable", false)
        config.put("disks", org.json.JSONArray().put(disk))

        File(staging, "vm-config.json").writeText(config.toString(2))
        File(staging, "vm-manifest.json").writeText(manifestText)
        File(staging, "image.version").writeText(version)
        // Swap the files in; a half-written install never looks current.
        val files = listOf("rootfs.ext4", KERNEL_ASSET, "vm-config.json", "vm-manifest.json", "image.version")
        for (name in files) {
            val from = File(staging, name)
            val to = File(baseDir, name)
            if (!from.renameTo(to)) {
                from.copyTo(to, overwrite = true)
                from.delete()
            }
        }
        staging.deleteRecursively()
    }

    fun reset() {
        baseDir.deleteRecursively()
    }

    private fun copyAsset(
        assetPath: String,
        dest: File,
        expectedSha: String,
        expectedBytes: Long,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        val digest = MessageDigest.getInstance("SHA-256")
        context.assets.open(assetPath).use { input ->
            dest.outputStream().use { out ->
                val buf = ByteArray(1 shl 16)
                var copied = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    digest.update(buf, 0, n)
                    out.write(buf, 0, n)
                    copied += n
                    onProgress?.invoke(copied, expectedBytes)
                }
            }
        }
        if (dest.length() != expectedBytes) {
            throw IOException("VM asset size mismatch: $assetPath")
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (!actual.equals(expectedSha, ignoreCase = true)) {
            throw IOException("VM asset checksum mismatch: $assetPath")
        }
    }

    companion object {
        const val ASSET_DIR = "runtime-avf"
        const val KERNEL_ASSET = "kernel.bin"

        /** The xkernel variant bundles its kernel; check the asset, not the device APEX. */
        fun hasBundledKernel(context: Context): Boolean = try {
            context.assets.list(ASSET_DIR)?.contains(KERNEL_ASSET) == true
        } catch (_: Exception) {
            false
        }
    }
}
