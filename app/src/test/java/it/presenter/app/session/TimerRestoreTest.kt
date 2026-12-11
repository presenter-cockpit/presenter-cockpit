package it.presenter.app.session

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import it.presenter.app.settings.Prefs
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** An end time saved before the app was closed: the session starts with it, without crashing. */
@RunWith(RobolectricTestRunner::class)
class TimerRestoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun startWithEnd(end: Long): PresenterSession {
        Prefs(context).presentationEnd = end
        return PresenterSession(context).also { shadowOf(Looper.getMainLooper()).idle() }
    }

    @Test
    fun `an end already passed shows red at launch`() {
        val session = startWithEnd(System.currentTimeMillis() - 60_000L)
        assertEquals(TimerPhase.RED, session.timerPhase)
    }

    @Test
    fun `an end that is near shows its colour at launch`() {
        val session = startWithEnd(System.currentTimeMillis() + 60_000L)
        assertEquals(TimerPhase.of(60_000L, session.settings.timerYellowMinutes, session.settings.timerOrangeMinutes), session.timerPhase)
    }
}
