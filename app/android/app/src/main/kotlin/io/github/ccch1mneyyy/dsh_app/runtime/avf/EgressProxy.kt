package io.github.ccch1mneyyy.dsh_app.runtime.avf

import android.content.Context
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.security.KeyStore
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket
import kotlin.concurrent.thread

/**
 * App-side egress for the AVF guest: the custom-VM path has no virtio-net, so
 * the guest's egress bridge (vsock-tcp-bridge -c 13082 3082) tunnels outbound
 * requests over vsock:[EGRESS_PORT] to this listener, which dials the real
 * target with the App's network. Speaks the same minimal proxy protocol as the
 * guest side: CONNECT host:port (HTTPS) and absolute-form HTTP requests.
 *
 * Optional policy (files/egress.json, see [EgressConfig]):
 *  - allow/deny host lists; a refused host gets 403 before anything is dialed;
 *  - hosts in `mitmHosts` are TLS-terminated here with the bundled egress cert
 *    (egress/leaf.p12, CA appended to the guest trust bundle by
 *    build-vm-image.sh) so request headers/URLs can be rewritten: every
 *    occurrence of a mapped fake secret is replaced with its real value. The
 *    guest (and the model) only ever holds the fake token; the real one never
 *    leaves the App.
 *
 * Transport contract (vm-manifest.json vsock.transportContract): the vsock side
 * is never half-closed; pumps run until either side fully closes.
 */
class EgressProxy(
    private val context: Context? = null,
    private val log: (String) -> Unit = {},
) {
    @Volatile private var listener: VsockListener? = null
    @Volatile private var running = false
    @Volatile private var config: EgressConfig? = null
    @Volatile private var mitmContext: SSLContext? = null
    /** Hosts the person allowed for this VM run (allow_once / allow_always). */
    private val sessionAllowed: MutableSet<String> = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap())
    /** Hosts the person refused for this VM run (no repeated prompt). */
    private val sessionDenied: MutableSet<String> = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap())

    @Synchronized fun start() {
        check(!running) { "already started" }
        if (context != null) {
            val cfg = EgressConfig.load(File(context.filesDir, CONFIG_FILE))
            if (cfg != null) {
                config = cfg
                if (cfg.mitmHosts.isNotEmpty()) {
                    mitmContext = loadMitmContext(context)
                }
                log(
                    "[dsh-app] egress policy: mitm=${cfg.mitmHosts.size} host(s), " +
                        "allow=${cfg.allowHosts?.size ?: "all"}, askUnknown=${cfg.askUnknown}, " +
                        "deny=${cfg.denyHosts.size}, secrets=${cfg.secrets.size}"
                )
            } else {
                log("[dsh-app] egress policy: none (transparent tunnel)")
            }
        }
        val l = Vsock.listen(EGRESS_PORT)
        listener = l
        running = true
        thread(name = "avf-egress-accept", isDaemon = true) {
            while (running) {
                val guest = try { l.accept() } catch (_: Exception) { break }
                // A guest that hung up while an approval was pending makes the
                // reply write fail; never let that kill the process.
                thread(name = "avf-egress", isDaemon = true) {
                    try { serve(guest) } catch (_: Throwable) { close(guest) }
                }
            }
        }
        log("[dsh-app] egress listener on vsock:$EGRESS_PORT")
    }

    @Synchronized fun stop() {
        running = false
        try { listener?.close() } catch (_: Exception) {}
        listener = null
    }

    private enum class Gate { ALLOW, DENY, ASK }

    private enum class DenyWhy { USER, TIMEOUT, POLICY, UNAVAILABLE }

    private sealed interface Verdict {
        object Allow : Verdict
        class Deny(val why: DenyWhy) : Verdict
    }

    private fun gate(cfg: EgressConfig, host: String): Gate {
        val key = host.lowercase()
        if (EgressConfig.hostMatch(cfg.denyHosts, host) || sessionDenied.contains(key)) return Gate.DENY
        val allow = cfg.allowHosts
        if (EgressConfig.hostMatch(allow ?: emptyList(), host) || sessionAllowed.contains(key)) return Gate.ALLOW
        // Legacy configs (no allowHosts, no askUnknown) keep the transparent allow-all behaviour.
        if (allow == null && !cfg.askUnknown) return Gate.ALLOW
        return if (cfg.askUnknown) Gate.ASK else Gate.DENY
    }

    /**
     * Applies the host policy: explicit deny answers 403; an unknown host asks
     * the person (when askUnknown). allow_once remembers the host for this VM
     * session, allow_always also persists it into egress.json, deny remembers
     * the refusal for this run.
     */
    private fun admit(cfg: EgressConfig, host: String): Verdict {
        when (gate(cfg, host)) {
            Gate.ALLOW -> return Verdict.Allow
            Gate.DENY -> return Verdict.Deny(if (sessionDenied.contains(host.lowercase())) DenyWhy.USER else DenyWhy.POLICY)
            Gate.ASK -> {}
        }
        return when (EgressApprovals.request(host)) {
            "allow_always" -> {
                sessionAllowed.add(host.lowercase())
                persistAllow(host, cfg)
                log("[dsh-app] egress approved host=$host (always)")
                Verdict.Allow
            }
            "allow_once" -> {
                sessionAllowed.add(host.lowercase())
                log("[dsh-app] egress approved host=$host (session)")
                Verdict.Allow
            }
            "timeout" -> {
                // Nobody answered in time: fail this request but keep asking next time.
                log("[dsh-app] egress approval timed out host=$host")
                Verdict.Deny(DenyWhy.TIMEOUT)
            }
            "unavailable" -> {
                log("[dsh-app] egress approval unavailable host=$host")
                Verdict.Deny(DenyWhy.UNAVAILABLE)
            }
            else -> {
                sessionDenied.add(host.lowercase())
                log("[dsh-app] egress denied host=$host (by user)")
                Verdict.Deny(DenyWhy.USER)
            }
        }
    }

    /** What the model/client reads when its request is refused. */
    private fun denyBody(host: String, why: DenyWhy): String = when (why) {
        DenyWhy.USER ->
            "Network access to $host was denied by the user. Do not retry this request, do not try another URL or another tool to reach this host; report the denial to the user."
        DenyWhy.TIMEOUT ->
            "Network access to $host was not approved in time; the request was not sent. You may ask the user to approve it."
        DenyWhy.POLICY ->
            "Network access to $host is blocked by network policy."
        DenyWhy.UNAVAILABLE ->
            "Network access to $host could not be approved because the approval UI is unavailable."
    }

    private fun denyResponse(body: String): ByteArray {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val head = "HTTP/1.1 403 Forbidden\r\nContent-Type: text/plain; charset=utf-8\r\n" +
            "X-Dsh-Egress: deny\r\n" +
            "Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        return head.toByteArray(Charsets.ISO_8859_1) + bytes
    }

    /**
     * Refuses a request. For HTTPS hosts our egress leaf certificate covers,
     * the CONNECT is accepted and answered over TLS with the 403 + explanation,
     * so the client (web_fetch / node fetch) surfaces the message ("denied by
     * the user") in its result instead of a bare proxy tunnel error; otherwise
     * a plain 403 with the same body goes straight back.
     */
    private fun denyGuest(guest: VsockConnection, host: String, port: Int, isConnect: Boolean, why: DenyWhy) {
        val body = denyBody(host, why)
        val sc = mitmContext
        if (isConnect && port == 80) {
            // Clients that tunnel plain HTTP with CONNECT (undici does): accept the
            // tunnel, then answer the tunnelled request with the 403 + message.
            if (denyViaTunnel(guest, body)) return
        } else if (isConnect && sc != null && EgressConfig.hostMatch(DENY_PAGE_HOSTS, host)) {
            if (denyViaMitm(guest, host, port, sc, body)) return
        }
        try {
            guest.output.write(denyResponse(body))
            guest.output.flush()
            // Let the vsock drain before close, or the body is lost in flight.
            Thread.sleep(250)
        } catch (_: Exception) {}
        close(guest)
    }

    /** Plain-HTTP CONNECT tunnel: accept, read the request head, answer 403 + body. */
    private fun denyViaTunnel(guest: VsockConnection, body: String): Boolean {
        try {
            guest.output.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
            guest.output.flush()
            val head = StringBuilder()
            while (head.length < 65536) {
                val b = try { guest.input.read() } catch (_: Exception) { -1 }
                if (b < 0) break
                head.append(b.toChar())
                if (head.endsWith("\r\n\r\n")) break
            }
            guest.output.write(denyResponse(body))
            guest.output.flush()
            Thread.sleep(250)
            close(guest)
            return true
        } catch (_: Exception) {
            close(guest)
            return false
        }
    }

    /** TLS-terminated 403 page for a refused host: same loopback bridge as handleMitm, no upstream. */
    private fun denyViaMitm(guest: VsockConnection, host: String, port: Int, sslCtx: SSLContext, body: String): Boolean {
        var server: SSLServerSocket? = null
        var pipe: Socket? = null
        var tls: SSLSocket? = null
        try {
            server = sslCtx.serverSocketFactory.createServerSocket(0, 1, InetAddress.getByName("127.0.0.1")) as SSLServerSocket
            pipe = Socket()
            pipe.connect(InetSocketAddress(InetAddress.getByName("127.0.0.1"), server.localPort), 5000)
            pipe.tcpNoDelay = true
            guest.output.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
            guest.output.flush()
            val toServer = pumpRaw(guest.input, pipe.getOutputStream())
            val toGuest = pumpRaw(pipe.getInputStream(), guest.output)
            tls = server.accept() as SSLSocket
            val params = tls.sslParameters
            params.applicationProtocols = arrayOf("http/1.1")
            tls.sslParameters = params
            if (readHttpHead(tls.inputStream) == null) return true
            tls.outputStream.write(denyResponse(body))
            tls.outputStream.flush()
            runCatching { tls.close() }
            runCatching { toGuest.join(3000) }
            close(guest)
            runCatching { pipe.close() }
            runCatching { toServer.join(1000) }
            return true
        } catch (t: Throwable) {
            log("[dsh-app] egress deny page failed host=$host: ${t.javaClass.simpleName}: ${t.message}")
            return false
        } finally {
            runCatching { tls?.close() }
            runCatching { pipe?.close() }
            runCatching { server?.close() }
            close(guest)
        }
    }

    /** Adds [host] to allowHosts in memory and in files/egress.json. */
    @Synchronized private fun persistAllow(host: String, cfg: EgressConfig) {
        cfg.addAllow(host)
        val ctx = context ?: return
        val file = File(ctx.filesDir, CONFIG_FILE)
        try {
            val j = JSONObject(file.readText())
            val arr = j.optJSONArray("allowHosts") ?: org.json.JSONArray()
            var exists = false
            for (i in 0 until arr.length()) {
                if (arr.getString(i).equals(host, ignoreCase = true)) exists = true
            }
            if (!exists) arr.put(host)
            j.put("allowHosts", arr)
            file.writeText(j.toString(2))
        } catch (t: Exception) {
            log("[dsh-app] egress persist failed: ${t.message}")
        }
    }

    private fun loadMitmContext(ctx: Context): SSLContext {
        val ks = KeyStore.getInstance("PKCS12")
        ctx.assets.open(MITM_P12_ASSET).use { ks.load(it, MITM_P12_PASSWORD.toCharArray()) }
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
        kmf.init(ks, MITM_P12_PASSWORD.toCharArray())
        val sc = SSLContext.getInstance("TLS")
        sc.init(kmf.keyManagers, null, null)
        return sc
    }

    private fun serve(guest: VsockConnection) {
        val head = StringBuilder()
        val input = guest.input
        // Read the request head byte-wise: a CONNECT head is tiny and the TLS
        // ClientHello that follows must stay in the stream for the pump.
        while (head.length < 65536) {
            val b = try { input.read() } catch (_: Exception) { -1 }
            if (b < 0) { close(guest); return }
            head.append(b.toChar())
            if (head.endsWith("\r\n\r\n")) break
        }
        val headStr = head.toString()
        val eol = headStr.indexOf("\r\n")
        val requestLine = (if (eol >= 0) headStr.substring(0, eol) else headStr).split(" ")
        if (requestLine.size < 2) { close(guest); return }
        val method = requestLine[0]
        val target = requestLine[1]
        val host: String
        val port: Int
        if (method == "CONNECT") {
            val hp = target.split(":")
            host = hp[0]
            port = hp.getOrNull(1)?.toIntOrNull() ?: 443
        } else {
            val url = try { java.net.URL(target) } catch (_: Exception) { close(guest); return }
            host = url.host
            port = if (url.port > 0) url.port else 80
        }
        val cfg = config
        if (cfg != null) {
            when (val v = admit(cfg, host)) {
                Verdict.Allow -> {}
                is Verdict.Deny -> {
                    if (v.why == DenyWhy.POLICY) log("[dsh-app] egress denied host=$host")
                    denyGuest(guest, host, port, method == "CONNECT", v.why)
                    return
                }
            }
        }
        if (method == "CONNECT") {
            val sc = mitmContext
            if (cfg != null && sc != null && cfg.mitm(host)) {
                handleMitm(guest, host, port, sc, cfg)
                return
            }
        }
        var forwardHead = headStr
        if (cfg != null && method != "CONNECT") {
            val rw = rewriteHead(headStr, host, cfg.secrets, forceClose = false)
            if (rw.hits > 0) log("[dsh-app] egress substitute host=$host hits=${rw.hits}")
            forwardHead = String(rw.head, Charsets.ISO_8859_1)
        }
        val remote = Socket()
        try {
            remote.connect(InetSocketAddress(host, port), 10_000)
        } catch (_: IOException) {
            try { guest.output.write("HTTP/1.1 502 Bad Gateway\r\n\r\n".toByteArray()) } catch (_: Exception) {}
            close(guest)
            return
        }
        remote.tcpNoDelay = true
        try {
            if (method == "CONNECT") {
                guest.output.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
                guest.output.flush()
            } else {
                remote.getOutputStream().write(forwardHead.toByteArray(Charsets.ISO_8859_1))
            }
        } catch (_: IOException) {
            // The guest gave up while waiting for the approval; drop this one.
            close(remote)
            close(guest)
            return
        }
        pump(guest, guest.input, remote, remote.getOutputStream())
        pump(remote, remote.getInputStream(), guest, guest.output)
    }

    /**
     * TLS-terminating path for a MITM host: terminate the guest's TLS with the
     * bundled egress cert, rewrite the request head (fake -> real secrets, force
     * Connection: close so the response ends the exchange), forward over a real
     * TLS connection to the upstream host, and stream the response back.
     */
    private fun handleMitm(guest: VsockConnection, host: String, port: Int, sslCtx: SSLContext, cfg: EgressConfig) {
        var server: SSLServerSocket? = null
        var pipe: Socket? = null
        var tls: SSLSocket? = null
        var upstream: SSLSocket? = null
        val pumps = ArrayList<Thread>()
        try {
            // SSLServerSocket needs a Socket; our transport is a vsock fd exposed
            // as streams, so bridge it over a loopback TCP pair.
            server = sslCtx.serverSocketFactory.createServerSocket(0, 1, InetAddress.getByName("127.0.0.1")) as SSLServerSocket
            pipe = Socket()
            pipe.connect(InetSocketAddress(InetAddress.getByName("127.0.0.1"), server.localPort), 5000)
            pipe.tcpNoDelay = true
            guest.output.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
            guest.output.flush()
            val toServer = pumpRaw(guest.input, pipe.getOutputStream())
            val toGuest = pumpRaw(pipe.getInputStream(), guest.output)
            pumps.add(toServer); pumps.add(toGuest)
            tls = server.accept() as SSLSocket
            val params = tls.sslParameters
            params.applicationProtocols = arrayOf("http/1.1")
            tls.sslParameters = params
            val (headText, leftover) = readHttpHead(tls.inputStream) ?: return
            val rw = rewriteHead(headText, host, cfg.secrets, forceClose = true)
            if (rw.hits > 0) log("[dsh-app] egress substitute host=$host hits=${rw.hits}")
            val rawUp = Socket()
            rawUp.connect(InetSocketAddress(host, port), 10_000)
            val up = SSLContext.getDefault().socketFactory.createSocket(rawUp, host, port, true) as SSLSocket
            upstream = up
            val upParams = up.sslParameters
            upParams.endpointIdentificationAlgorithm = "HTTPS"
            upParams.serverNames = listOf(SNIHostName(host))
            up.sslParameters = upParams
            up.soTimeout = 120_000
            up.outputStream.write(rw.head)
            if (leftover.isNotEmpty()) up.outputStream.write(leftover)
            up.outputStream.flush()
            val toUpstream = pumpRaw(tls.inputStream, up.outputStream)
            val toClient = pumpRaw(up.inputStream, tls.outputStream)
            pumps.add(toUpstream); pumps.add(toClient)
            // Upstream closes after the response (Connection: close). Flush the
            // TLS server side so the loopback pump delivers the last bytes, then
            // end the guest side.
            toClient.join()
            runCatching { upstream.close() }
            runCatching { tls.close() }
            runCatching { toGuest.join(3000) }
            close(guest)
            runCatching { pipe.close() }
            runCatching { toServer.join(1000) }
        } catch (t: Throwable) {
            log("[dsh-app] egress mitm failed host=$host: ${t.javaClass.simpleName}: ${t.message}")
        } finally {
            runCatching { upstream?.close() }
            runCatching { tls?.close() }
            runCatching { pipe?.close() }
            runCatching { server?.close() }
            pumps.forEach { it.interrupt() }
            close(guest)
        }
    }

    private fun pumpRaw(input: InputStream, output: OutputStream): Thread = thread(name = "avf-egress-mitm-pump", isDaemon = true) {
        try {
            val buf = ByteArray(16384)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                output.write(buf, 0, n)
                output.flush()
            }
        } catch (_: Exception) {
        }
    }

    private fun pump(from: Closeable, input: InputStream, to: Closeable, output: OutputStream) {
        thread(name = "avf-egress-pump", isDaemon = true) {
            try {
                val buf = ByteArray(16384)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    output.write(buf, 0, n)
                    output.flush()
                }
            } catch (_: Exception) {
            } finally {
                close(from)
                close(to)
            }
        }
    }

    private fun close(c: Closeable) {
        try { c.close() } catch (_: Exception) {}
    }

    /** Reads one HTTP/1.1 head; returns the head text and any body bytes read with it. */
    private fun readHttpHead(input: InputStream): Pair<String, ByteArray>? {
        val buf = ByteArrayOutputStream()
        val tmp = ByteArray(4096)
        while (buf.size() < 65536) {
            val n = input.read(tmp)
            if (n < 0) return null
            if (n == 0) continue
            buf.write(tmp, 0, n)
            val arr = buf.toByteArray()
            val end = indexOfHeadEnd(arr)
            if (end >= 0) {
                val head = String(arr, 0, end + 4, Charsets.ISO_8859_1)
                return head to arr.copyOfRange(end + 4, arr.size)
            }
        }
        return null
    }

    private fun indexOfHeadEnd(b: ByteArray): Int {
        for (i in 0..b.size - 4) {
            if (b[i] == 13.toByte() && b[i + 1] == 10.toByte() && b[i + 2] == 13.toByte() && b[i + 3] == 10.toByte()) return i
        }
        return -1
    }

    private class HeadRewrite(val head: ByteArray, val hits: Int)

    /**
     * Rewrites a request head for [host]: mapped fake tokens in the request
     * target and in header values (Basic credentials are base64-decoded,
     * replaced and re-encoded) become their real values; with [forceClose] the
     * Connection header is replaced by `Connection: close`.
     */
    private fun rewriteHead(headText: String, host: String, secrets: List<EgressConfig.Secret>, forceClose: Boolean): HeadRewrite {
        val lines = headText.split("\r\n").filter { it.isNotEmpty() }
        if (lines.isEmpty()) return HeadRewrite(headText.toByteArray(Charsets.ISO_8859_1), 0)
        val applicable = secrets.filter { it.hosts.isEmpty() || EgressConfig.hostMatch(it.hosts, host) }
        var hits = 0
        var first = lines[0]
        val parts = first.split(" ")
        if (parts.size >= 3) {
            var target = parts[1]
            for (s in applicable) target = replaceCounting(target, s.fake, s.real) { hits += it }
            first = "${parts[0]} $target ${parts[2]}"
        }
        val out = ArrayList<String>()
        out.add(first)
        for (i in 1 until lines.size) {
            val line = lines[i]
            val colon = line.indexOf(':')
            if (colon <= 0) { out.add(line); continue }
            val name = line.substring(0, colon).trim()
            val lname = name.lowercase()
            if (lname == "connection" || lname == "proxy-connection") continue
            var value = line.substring(colon + 1).trim()
            if (applicable.isNotEmpty()) {
                if (lname == "authorization" && value.startsWith("Basic ", ignoreCase = true)) {
                    val b64 = value.substring(6).trim()
                    val decoded = runCatching { String(java.util.Base64.getDecoder().decode(b64), Charsets.ISO_8859_1) }.getOrNull()
                    if (decoded != null) {
                        var nd: String = decoded
                        for (s in applicable) nd = replaceCounting(nd, s.fake, s.real) { hits += it }
                        if (nd != decoded) {
                            value = "Basic " + java.util.Base64.getEncoder().encodeToString(nd.toByteArray(Charsets.ISO_8859_1))
                        }
                    }
                } else {
                    for (s in applicable) value = replaceCounting(value, s.fake, s.real) { hits += it }
                }
            }
            out.add("$name: $value")
        }
        if (forceClose) out.add("Connection: close")
        val text = out.joinToString("\r\n") + "\r\n\r\n"
        return HeadRewrite(text.toByteArray(Charsets.ISO_8859_1), hits)
    }

    private fun replaceCounting(s: String, from: String, to: String, onHit: (Int) -> Unit): String {
        if (from.isEmpty() || !s.contains(from)) return s
        val sb = StringBuilder()
        var idx = 0
        var count = 0
        while (true) {
            val i = s.indexOf(from, idx)
            if (i < 0) { sb.append(s, idx, s.length); break }
            sb.append(s, idx, i).append(to)
            count++
            idx = i + from.length
        }
        onHit(count)
        return sb.toString()
    }

    /** Host allow/deny and fake->real secret mapping, loaded from files/egress.json. */
    private class EgressConfig(
        val mitmHosts: List<String>,
        var allowHosts: List<String>?,
        val askUnknown: Boolean,
        val denyHosts: List<String>,
        val secrets: List<Secret>,
    ) {
        class Secret(val fake: String, val real: String, val hosts: List<String>)

        fun addAllow(host: String) {
            val cur = allowHosts
            allowHosts = when {
                cur == null -> listOf(host)
                cur.any { it.equals(host, ignoreCase = true) } -> cur
                else -> cur + host
            }
        }

        fun mitm(host: String): Boolean = hostMatch(mitmHosts, host)

        companion object {
            fun hostMatch(patterns: List<String>, host: String): Boolean {
                val h = host.lowercase()
                return patterns.any { p ->
                    val pat = p.trim().lowercase()
                    pat == h || (pat.startsWith("*.") && h.endsWith(pat.substring(1)))
                }
            }

            fun load(file: File): EgressConfig? {
                if (!file.isFile) return null
                val j = try { JSONObject(file.readText()) } catch (_: Exception) { return null }
                fun strings(name: String): List<String>? = j.optJSONArray(name)?.let { a ->
                    (0 until a.length()).map { a.getString(it) }
                }
                val secrets = j.optJSONArray("secrets")?.let { a ->
                    (0 until a.length()).map { i ->
                        val s = a.getJSONObject(i)
                        val hosts = s.optJSONArray("hosts")?.let { h ->
                            (0 until h.length()).map { h.getString(it) }
                        } ?: emptyList()
                        Secret(s.getString("fake"), s.getString("real"), hosts)
                    }
                } ?: emptyList()
                return EgressConfig(
                    mitmHosts = strings("mitmHosts") ?: emptyList(),
                    allowHosts = strings("allowHosts"),
                    askUnknown = j.optBoolean("askUnknown", false),
                    denyHosts = strings("denyHosts") ?: emptyList(),
                    secrets = secrets,
                )
            }
        }
    }

    companion object {
        const val EGRESS_PORT = 3082
        /** Hosts covered by the egress leaf certificate (assets/egress/leaf.p12 SAN list). */
        private val DENY_PAGE_HOSTS = listOf(
            "api.deepseek.com", "deepseek.com", "*.deepseek.com",
            "gitee.com", "*.gitee.com",
            "github.com", "*.github.com", "api.github.com", "raw.githubusercontent.com",
            "openai.com", "*.openai.com", "anthropic.com", "*.anthropic.com", "*.googleapis.com",
            "www.baidu.com", "baidu.com", "*.baidu.com",
        )
        private const val CONFIG_FILE = "egress.json"
        private const val MITM_P12_ASSET = "egress/leaf.p12"
        private const val MITM_P12_PASSWORD = "dshgo"
    }
}
