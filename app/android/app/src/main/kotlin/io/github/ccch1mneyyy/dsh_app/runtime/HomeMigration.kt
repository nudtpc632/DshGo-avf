package io.github.ccch1mneyyy.dsh_app.runtime

import io.github.ccch1mneyyy.dsh_app.files.GuestFiles
import org.json.JSONObject
import java.io.File
import java.nio.file.Files
import java.util.Base64

/**
 * One-way DSH_HOME copy when the user switches launch backend (PRoot ↔ AVF).
 * The two backends keep separate homes (PRoot: rootfs/root/.dsh; AVF: guest
 * tmpfs snapshotted into prefs), so without this a switch looks like losing
 * every provider and conversation. The source is never modified or deleted:
 * switching back finds the old home intact.
 *
 * Only regular files are carried, matching vm-ctl's save/restore contract.
 * Symlinks in the PRoot home are resolved through [GuestFiles] (l2s/tawc).
 */
object HomeMigration {
    /** Same ceiling as vm-ctl restore (decoded bytes). */
    const val MAX_BYTES = 64L * 1024 * 1024

    /** PRoot DSH_HOME regular files as base64, keyed by path relative to the home. */
    fun exportProot(rootfs: File, phoneRoot: String): Map<String, String> {
        val home = File(rootfs, "root/.dsh")
        if (!home.isDirectory) return emptyMap()
        val out = LinkedHashMap<String, String>()
        var total = 0L
        home.walkTopDown().forEach { f ->
            if (!f.isFile) return@forEach
            val rel = f.relativeTo(home).path.replace(File.separatorChar, '/')
            // Resolve through the guest world so l2s/tawc links read their target.
            val source = if (Files.isSymbolicLink(f.toPath()))
                GuestFiles.resolve(rootfs, "/root/.dsh/$rel", phoneRoot) ?: return@forEach
            else f
            val bytes = source.readBytes()
            total += bytes.size
            if (total > MAX_BYTES) throw IllegalStateException("home too large to migrate")
            out[rel] = Base64.getEncoder().encodeToString(bytes)
        }
        return out
    }

    /**
     * Writes an AVF snapshot (base64 map) into the PRoot home. Paths are
     * validated like vm-ctl restore: relative, no "..", no @phone/ entries.
     * Existing files are overwritten; files absent from the snapshot are left
     * alone (the target home may hold newer data the user chose to keep).
     */
    fun importToProot(rootfs: File, files: Map<String, String>): Int {
        var total = 0L
        for ((rel, b64) in files) {
            if (rel.startsWith("/") || rel.split('/').contains("..") || rel.startsWith("@phone/")) {
                throw IllegalArgumentException("bad path: $rel")
            }
            total += Base64.getDecoder().decode(b64).size
            if (total > MAX_BYTES) throw IllegalStateException("snapshot too large to migrate")
        }
        val home = File(rootfs, "root/.dsh")
        var n = 0
        for ((rel, b64) in files) {
            if (rel.startsWith("@phone/")) continue
            val dest = File(home, rel)
            // A symlink at the destination must not redirect the write outside the home.
            if (Files.isSymbolicLink(dest.toPath())) Files.delete(dest.toPath())
            dest.parentFile!!.mkdirs()
            dest.writeBytes(Base64.getDecoder().decode(b64))
            n++
        }
        return n
    }

    /** Reads the persisted AVF snapshot (prefs `avf_dsh_home_state`); empty when none. */
    fun avfSnapshot(json: String?): Map<String, String> {
        if (json.isNullOrEmpty()) return emptyMap()
        val obj = JSONObject(json)
        return obj.keys().asSequence().associateWith { obj.getString(it) }
    }

    /** Serializes a base64 file map the way AvfProcess.saveState persists it. */
    fun snapshotJson(files: Map<String, String>): String {
        val obj = JSONObject()
        files.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }
}