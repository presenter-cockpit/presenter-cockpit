package it.presenter.app.ui

import it.presenter.app.deep.AppRig
import it.presenter.app.doc.DocSource
import it.presenter.app.remote.ServerProfile
import it.presenter.app.tabs.LinkStatus
import java.net.ServerSocket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Connection bar of a remote PDF without its server: what it offers, and the password given there. */
@RunWith(RobolectricTestRunner::class)
class RemoteDocBannerTest {
    private val rig = AppRig()

    /** A saved server on a local port where nobody listens: the connection is refused at once. */
    private fun closedServer(): ServerProfile {
        val port = ServerSocket(0).use { it.localPort }
        return ServerProfile(name = "test", host = "127.0.0.1", port = port, user = "u").also(rig.session::saveServer)
    }

    @Test
    fun `each reason offers what the work tabs offer`() {
        assertEquals(LinkStatus.Locked, linkStatusOf(DocSource.Offline.KEY_LOCKED, null))
        assertEquals(LinkStatus.PasswordLocked, linkStatusOf(DocSource.Offline.PASSWORD_LOCKED, null))
        assertEquals(LinkStatus.KeyInvalid, linkStatusOf(DocSource.Offline.KEY_INVALID, null))
        assertEquals(LinkStatus.HostKeyChanged, linkStatusOf(DocSource.Offline.HOST_KEY_CHANGED, null))
        val needs = linkStatusOf(DocSource.Offline.NEEDS_PASSWORD, null) as LinkStatus.NeedsPassword
        assertFalse(needs.wrong)
        // Nothing to unlock or type: the bar says why the tablet copy is in use, with retry.
        assertNull(linkStatusOf(DocSource.Offline.NETWORK, null))
        assertNull(linkStatusOf(DocSource.Offline.NO_SERVER, null))
    }

    @Test
    fun `an unreachable server is retried and every failure counts`() {
        val src = DocSource.Remote(closedServer().id, "/home/u/talk.pdf")
        assertNull(src.stamp(rig.app))
        assertEquals(DocSource.Offline.NETWORK, src.offline)
        assertEquals(1, src.failures)
        assertFalse(src.connecting)
        // Not again before the delay, at once after a tap on retry.
        assertNull(src.stamp(rig.app))
        assertEquals(1, src.failures)
        src.retrySoon()
        assertNull(src.stamp(rig.app))
        assertEquals(2, src.failures)
        assertEquals(DocSource.Offline.NETWORK, src.offline)
    }

    @Test
    fun `a password typed in the bar goes to the server's connection`() {
        val src = DocSource.Remote(closedServer().id, "/home/u/talk.pdf")
        src.usePassword("secret")
        assertEquals("secret", src.link?.password)
        // Refused again: the bar says the password is wrong.
        val status = linkStatusOf(DocSource.Offline.NEEDS_PASSWORD, src.link) as LinkStatus.NeedsPassword
        assertTrue(status.wrong)
        // The retry is not held back by the delay.
        assertNull(src.stamp(rig.app))
        assertEquals(1, src.failures)
    }

    @Test
    fun `a server no longer saved is offline without retry`() {
        val src = DocSource.Remote("gone", "/home/u/talk.pdf")
        assertNull(src.stamp(rig.app))
        assertEquals(DocSource.Offline.NO_SERVER, src.offline)
        assertNull(src.link)
    }
}
