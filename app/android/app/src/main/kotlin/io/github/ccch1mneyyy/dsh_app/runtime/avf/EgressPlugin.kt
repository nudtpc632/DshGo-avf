package io.github.ccch1mneyyy.dsh_app.runtime.avf

import android.os.Handler
import android.os.Looper
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

/** Bridges egress network approvals (host-side [EgressProxy]) to the Flutter UI over `dsh/egress`. */
class EgressPlugin : FlutterPlugin, MethodChannel.MethodCallHandler {
    private lateinit var channel: MethodChannel
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var attached = false

    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        channel = MethodChannel(binding.binaryMessenger, CHANNEL)
        channel.setMethodCallHandler(this)
        attached = true
        EgressApprovals.listener = object : EgressApprovals.Listener {
            override fun onRequest(id: String, host: String) {
                main.post {
                    if (attached) channel.invokeMethod("approvalRequest", mapOf("id" to id, "host" to host))
                }
            }

            override fun onWithdraw(id: String) {
                main.post {
                    if (attached) channel.invokeMethod("approvalWithdrawn", mapOf("id" to id))
                }
            }
        }
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        attached = false
        EgressApprovals.listener = null
        channel.setMethodCallHandler(null)
    }

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "approvalRespond" -> {
                val id = call.argument<String>("id")
                val decision = call.argument<String>("decision") ?: "deny"
                result.success(id != null && EgressApprovals.respond(id, decision))
            }
            else -> result.notImplemented()
        }
    }

    companion object {
        const val CHANNEL = "dsh/egress"
    }
}
