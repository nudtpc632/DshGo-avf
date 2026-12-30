package io.github.ccch1mneyyy.dsh_app.runtime.avf

import android.content.Context
import android.content.pm.PackageManager
import android.system.virtualmachine.VirtualMachine
import android.system.virtualmachine.VirtualMachineCallback
import android.system.virtualmachine.VirtualMachineConfig
import android.system.virtualmachine.VirtualMachineCustomImageConfig
import android.system.virtualmachine.VirtualMachineManager
import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import org.json.JSONObject

/**
 * Owns the AVF guest process.
 *
 * Primary path: the framework API (android.system.virtualmachine, from the virt
 * APEX on the boot classpath) — VirtualMachineManager.create() with a
 * VirtualMachineCustomImageConfig carrying our kernel/rootfs and, when present,
 * a SharedPath for the host workspace. virtmgr (spawned by the framework's
 * VirtualizationService) attaches the share as a vhost-user-fs device, the same
 * route the AOSP Linux Terminal app uses (appDomain=false: crosvm's fs device
 * is spawned by virtmgr).
 *
 * Fallback: the shell `vm run` tool (the path the original app used), used
 * when the framework API is unavailable or fails. That path cannot carry a
 * shared directory: `vm run`'s config schema has no shared-path field.
 *
 * Vsock in the framework path goes through VirtualMachine.connectVsock(port),
 * so no cid is needed; the `vm run` fallback learns its cid from the tool's
 * "with CID N" stdout line. Stopping either stops the framework VM or kills
 * our `vm run` process (the VM's requester).
 */
class AvfVm(private val context: Context, private val image: AvfImage) {
    @Volatile private var process: Process? = null
    @Volatile private var vm: VirtualMachine? = null
    @Volatile private var vmStopped = false
    @Volatile private var exitLatch: CountDownLatch? = null
    @Volatile private var exitCode: Int = -1
    @Volatile var cid: Int = -1
        private set

    val isAlive: Boolean get() = (vm != null && !vmStopped) || process?.isAlive == true

    /** Starts the VM: framework API (with shared workspace) when possible, else `vm run`. */
    @Synchronized fun start(onLog: (String) -> Unit) {
        check(!isAlive) { "VM already running" }
        check(image.installedVersion() != null) { "VM image not installed" }
        if (tryStartFramework(onLog)) return
        val console = File(image.baseDir, "vm-console.log")
        val argv = listOf(
            VM_TOOL, "run", "--name", NAME,
            // match_host exposes the host topology; the guest caps itself with
            // maxcpus=2 (boot params in vm-manifest.json), so the engine gets
            // 2 vCPUs regardless of how many cores the phone has.
            "--cpu-topology", "match_host",
            "--debug", "full",
            "--console", console.absolutePath,
            image.configFile.absolutePath,
        )
        onLog("[dsh-app] launching AVF VM: ${argv.joinToString(" ")}")
        val builder = ProcessBuilder(argv).directory(image.baseDir).redirectErrorStream(true)
        val p = builder.start()
        process = p
        cid = -1
        // Drain vm run's own output into the runtime log; the guest console goes to the file.
        // The first line carries the cid: `Created VM from "<config>" with CID N, state is ...`.
        Thread({
            try {
                p.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        if (cid < 0) {
                            CID_LINE.find(line)?.groupValues?.get(1)?.toIntOrNull()?.let { cid = it }
                        }
                        onLog("[vm] $line")
                    }
                }
            } catch (_: Exception) {
            }
        }, "avf-vm-out").apply { isDaemon = true }.start()
    }

    /**
     * Launches the VM through VirtualMachineManager with our kernel/rootfs and
     * a SharedPath for the host workspace. Returns false so the caller falls
     * back to `vm run` when the framework API is unavailable or refuses.
     */
    private fun tryStartFramework(onLog: (String) -> Unit): Boolean {
        var vmm: VirtualMachineManager? = null
        return try {
            val cfg = JSONObject(image.configFile.readText())
            val kernel = cfg.optString("kernel")
            val rootfs = cfg.optJSONArray("disks")?.optJSONObject(0)?.optString("image") ?: ""
            if (kernel.isEmpty() || rootfs.isEmpty()) return false
            val params = cfg.optString("params")
            val memMib = cfg.optInt("memory_mib", 2048)
            vmm = context.getSystemService(VirtualMachineManager::class.java) ?: run {
                onLog("[dsh-app] VirtualMachineManager unavailable")
                return false
            }
            // Drop a previously persisted VM with our name; the config is rebuilt per start.
            runCatching { vmm.get(NAME) }.getOrNull()?.let { old ->
                runCatching { old.stop() }
                runCatching { vmm.delete(NAME) }
            }
            val custom = VirtualMachineCustomImageConfig.Builder()
                .setName(NAME)
                .setOsName("dsh-go")
                .setKernelPath(kernel)
                .addDisk(VirtualMachineCustomImageConfig.Disk.RODisk(rootfs))
                .useNetwork(false)
                .useAutoMemoryBalloon(false)
            params.split(' ').filter { it.isNotEmpty() }.forEach { custom.addParam(it) }
            val shared = File(SHARE_DIR).takeIf { it.isDirectory }
            if (shared != null) {
                val entries = runCatching { shared.list()?.size }.getOrNull()
                onLog("[dsh-app] shared workspace ${shared.absolutePath}: entries=$entries")
                if (entries != null) {
                    val uid = android.os.Process.myUid()
                    // appDomain=false: virtmgr (the framework's service) spawns the
                    // crosvm fs device and wires it as vhost-user-fs, like the AOSP
                    // Linux Terminal app's emulated-storage share.
                    custom.addSharedPath(
                        VirtualMachineCustomImageConfig.SharedPath(
                            shared.absolutePath, uid, uid, 1000, 100, 7, SHARE_TAG, SHARE_TAG,
                            false, "",
                        )
                    )
                }
            }
            val config = VirtualMachineConfig.Builder(context)
                .setProtectedVm(false)
                .setMemoryBytes(memMib.toLong() * 1024L * 1024L)
                .setCpuTopology(VirtualMachineConfig.CPU_TOPOLOGY_MATCH_HOST)
                .setDebugLevel(VirtualMachineConfig.DEBUG_LEVEL_FULL)
                .setVmOutputCaptured(false)
                .setConnectVmConsole(false)
                .setCustomImageConfig(custom.build())
                .build()
            val latch = CountDownLatch(1)
            val machine = vmm.create(NAME, config)
            vm = machine
            vmStopped = false
            exitLatch = latch
            exitCode = -1
            cid = -1
            machine.setCallback(cbExecutor, object : VirtualMachineCallback {
                override fun onPayloadStarted(vm: VirtualMachine) {}
                override fun onPayloadReady(vm: VirtualMachine) {}
                override fun onPayloadFinished(vm: VirtualMachine, exitCode: Int) {}
                override fun onError(vm: VirtualMachine, errorCode: Int, message: String) {
                    onLog("[dsh-app] VM callback error: code=$errorCode $message")
                }
                override fun onStopped(vm: VirtualMachine, reason: Int) {
                    onLog("[dsh-app] VM stopped (reason=$reason)")
                    vmStopped = true
                    exitCode = 0
                    latch.countDown()
                }
            })
            machine.run()
            onLog("[dsh-app] launched AVF VM via VirtualMachineManager (name=$NAME)")
            true
        } catch (t: Throwable) {
            onLog("[dsh-app] VirtualMachineManager launch failed: ${t.javaClass.simpleName}: ${t.message}")
            runCatching { vm?.stop() }
            vm = null
            vmStopped = true
            exitLatch?.countDown()
            exitLatch = null
            cid = -1
            runCatching { vmm?.delete(NAME) }
            false
        }
    }

    /** True when the VM runs through VirtualMachineManager (vsock via connectVsock, no cid needed). */
    val isFramework: Boolean get() = vm != null

    /** Opens a connection to a guest vsock [port] through whichever backend launched the VM. */
    fun dialer(): VsockDialer = VsockDialer { port -> dial(port) }

    private fun dial(port: Int): VsockChannel {
        val machine = vm
        if (machine != null) {
            val pfd = try {
                machine.connectVsock(port.toLong())
            } catch (t: Throwable) {
                throw IOException("connectVsock($port): ${t.message}", t)
            }
            return PfdChannel(pfd)
        }
        val c = cid
        if (c <= 0) throw IOException("VM has no cid yet")
        return CidChannel(Vsock.connect(c, port))
    }

    /** The cid from the framework VM's crosvm or `vm run` stdout; null until known. */
    fun findCid(): Int? = cid.takeIf { it > 0 && isAlive }

    /** Stops the VM: framework stop, or kill the `vm run` requester. */
    @Synchronized fun stop() {
        val machine = vm
        if (machine != null) {
            vm = null
            cid = -1
            runCatching { machine.stop() }
            vmStopped = true
            exitLatch?.countDown()
            exitLatch = null
            return
        }
        val p = process
        if (p != null && p.isAlive) {
            p.destroy()
            if (!p.waitFor(5, java.util.concurrent.TimeUnit.SECONDS)) p.destroyForcibly()
        }
        process = null
        cid = -1
    }

    /** Waits for the VM to exit; returns its code (or -1). */
    fun awaitExit(): Int {
        val latch = exitLatch
        if (latch != null) {
            return try {
                latch.await()
                exitCode
            } catch (_: InterruptedException) {
                -1
            }
        }
        val p = process ?: return -1
        return try { p.waitFor() } catch (_: InterruptedException) { -1 }
    }

    companion object {
        const val NAME = "dsh-go"
        private const val VM_TOOL = "/apex/com.android.virt/bin/vm"
        private const val SHARE_DIR = "/storage/emulated/0/User/workspace"
        private const val SHARE_TAG = "android"
        private const val MANAGE_VM_PERMISSION = "android.permission.MANAGE_VIRTUAL_MACHINE"
        private const val CUSTOM_VM_PERMISSION = "android.permission.USE_CUSTOM_VIRTUAL_MACHINE"
        private val CID_LINE = Regex("""with CID (\d+)""")
        private val cbExecutor = Executors.newSingleThreadExecutor { r ->
            Thread(r, "avf-vm-cb").apply { isDaemon = true }
        }

        /**
         * Whether this device can run the AVF backend: the shell VM tool and a
         * guest kernel are present, and both development-level VM permissions
         * have been granted (`adb shell pm grant` once per install):
         * MANAGE_VIRTUAL_MACHINE for createVm, USE_CUSTOM_VIRTUAL_MACHINE for
         * the non-Microdroid image. Without them createVm fails with
         * EX_SECURITY, so the switch stays off rather than failing at start.
         * The JNI library is loaded lazily by [Vsock.available] at connect
         * time; a missing lib surfaces as a start failure, not a hidden switch.
         */
        fun supported(context: Context): Boolean =
            File(VM_TOOL).canExecute() &&
                AvfImage.hasBundledKernel(context) &&
                context.checkSelfPermission(MANAGE_VM_PERMISSION) == PackageManager.PERMISSION_GRANTED &&
                context.checkSelfPermission(CUSTOM_VM_PERMISSION) == PackageManager.PERMISSION_GRANTED
    }
}
