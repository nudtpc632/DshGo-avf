package io.github.ccch1mneyyy.dsh_app.runtime.avf

import org.json.JSONObject
import java.io.IOException
import java.nio.charset.StandardCharsets

/**
 * vm-ctl client: one JSON request line per vsock connection to guest port 3081
 * (bridged to 127.0.0.1:13081), one JSON response line, then the guest closes.
 * Never half-closes the write side (vsock.transportContract).
 */
object VmCtl {
    data class Status(val ready: Boolean, val token: String?, val baseUrl: String?)

    fun status(dial: VsockDialer, port: Int = CTL_PORT): Status {
        val resp = request(dial, port, JSONObject().put("cmd", "status"))
        if (!resp.optBoolean("ok")) throw IOException("vm-ctl status failed: ${resp.optString("error")}")
        return Status(
            ready = resp.optBoolean("ready"),
            token = if (resp.isNull("token")) null else resp.optString("token").ifEmpty { null },
            baseUrl = if (resp.isNull("baseUrl")) null else resp.optString("baseUrl").ifEmpty { null },
        )
    }

    /** DSH_HOME regular files as base64, keyed by relative path. */
    fun save(dial: VsockDialer, port: Int = CTL_PORT): Map<String, String> {
        val resp = request(dial, port, JSONObject().put("cmd", "save"))
        if (!resp.optBoolean("ok")) throw IOException("vm-ctl save failed: ${resp.optString("error")}")
        val files = resp.getJSONObject("files")
        return files.keys().asSequence().associateWith { files.getString(it) }
    }

    /**
     * Restores DSH_HOME files in request-line-sized batches: the guest drops
     * any request line over 1 MB (vm-ctl), so a whole snapshot above that
     * silently lost the restore ("empty response"). Each batch stays under
     * the line limit; a single file too large for one line fails loudly.
     */
    fun restore(dial: VsockDialer, files: Map<String, String>, port: Int = CTL_PORT): Int {
        var restored = 0
        var batch = LinkedHashMap<String, String>()
        var batchBytes = 0
        fun flush() {
            if (batch.isEmpty()) return
            val payload = JSONObject()
            batch.forEach { (k, v) -> payload.put(k, v) }
            val resp = request(dial, port, JSONObject().put("cmd", "restore").put("files", payload))
            if (!resp.optBoolean("ok")) throw IOException("vm-ctl restore failed: ${resp.optString("error")}")
            restored += resp.optInt("restored")
            batch = LinkedHashMap()
            batchBytes = 0
        }
        for ((rel, b64) in files) {
            // JSON line overhead: key, quotes, colon, comma; round up generously.
            val entryBytes = b64.length + rel.length + 8
            if (entryBytes > MAX_REQUEST_LINE_BYTES) {
                throw IOException("vm-ctl restore: file too large for one request line: $rel")
            }
            if (batchBytes + entryBytes > MAX_REQUEST_LINE_BYTES) flush()
            batch[rel] = b64
            batchBytes += entryBytes
        }
        flush()
        return restored
    }

    /** Under the guest's 1 MB request-line ceiling, with headroom for the envelope. */
    private const val MAX_REQUEST_LINE_BYTES = 768 * 1024

    private fun request(dial: VsockDialer, port: Int, body: JSONObject): JSONObject {
        dial.connect(port).use { conn ->
            conn.output.write((body.toString() + "\n").toByteArray(StandardCharsets.UTF_8))
            conn.output.flush()
            // Read to EOF: the guest closes after responding. No SHUT_WR.
            // Not readBytes(): it calls available() first, and FileInputStream
            // .available() on an AF_VSOCK fd (ioctl FIONREAD) fails with
            // EOPNOTSUPP on this kernel.
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(8192)
            while (true) {
                val n = conn.input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
            }
            val text = out.toString("UTF-8").trim()
            if (text.isEmpty()) throw IOException("vm-ctl: empty response")
            return JSONObject(text.lineSequence().first())
        }
    }

    const val CTL_PORT = 3081
}