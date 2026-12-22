package io.github.ccch1mneyyy.dsh_app.runtime.avf

import java.net.InetAddress
import java.net.ServerSocket
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class VsockForwarderTest {
    @Test fun startUsesTheRequestedLoopbackPort() {
        val probe = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
        val port = probe.localPort
        probe.close()

        val forwarder = VsockForwarder(1, 3080)
        try {
            assertEquals(port, forwarder.start(port))
        } finally {
            forwarder.stop()
        }
    }

    @Test fun startFailsWhenTheRequestedPortIsOccupied() {
        val occupied = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
        val forwarder = VsockForwarder(1, 3080)
        try {
            try {
                forwarder.start(occupied.localPort)
                fail("the forwarder must not choose a different port")
            } catch (_: java.net.BindException) {
            }
        } finally {
            forwarder.stop()
            occupied.close()
        }
    }
}
