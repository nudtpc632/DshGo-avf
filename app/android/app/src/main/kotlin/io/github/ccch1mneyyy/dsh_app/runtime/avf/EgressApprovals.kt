package io.github.ccch1mneyyy.dsh_app.runtime.avf

import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/**
 * Host-side bridge between [EgressProxy] (which sees the outbound host) and the
 * Flutter approval UI: the request is shown over the `dsh/egress` channel and
 * the waiting connection blocks until the person answers (or the timeout
 * denies). Requests for the same host coalesce into one pending prompt.
 */
object EgressApprovals {
    interface Listener {
        fun onRequest(id: String, host: String)

        /** The request expired unanswered; the card must come off the screen. */
        fun onWithdraw(id: String)
    }

    @Volatile var listener: Listener? = null

    private class Pending(val id: String, val host: String) {
        val future = CompletableFuture<String>()
    }

    private val lock = Any()
    private val byId = HashMap<String, Pending>()
    private val byHost = HashMap<String, Pending>()

    /** Blocks until answered; returns allow_once | allow_always | deny | timeout | unavailable. */
    fun request(host: String): String {
        val l = listener ?: return "unavailable"
        val key = host.lowercase()
        val p: Pending
        val created: Boolean
        synchronized(lock) {
            val existing = byHost[key]
            if (existing != null) {
                p = existing
                created = false
            } else {
                p = Pending(UUID.randomUUID().toString(), host)
                byId[p.id] = p
                byHost[key] = p
                created = true
            }
        }
        if (created) l.onRequest(p.id, host)
        return try {
            p.future.get(ASK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        } catch (_: Exception) {
            if (decide(p.id, "timeout")) l.onWithdraw(p.id)
            "timeout"
        }
    }

    fun respond(id: String, decision: String): Boolean = decide(id, decision)

    private fun decide(id: String, decision: String): Boolean {
        val p: Pending
        synchronized(lock) {
            p = byId.remove(id) ?: return false
            if (byHost[p.host.lowercase()] === p) byHost.remove(p.host.lowercase())
        }
        p.future.complete(decision)
        return true
    }

    private const val ASK_TIMEOUT_SECONDS = 120L
}
