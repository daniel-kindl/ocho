package dev.danielkindl.ocho.data.session

import android.app.Notification
import androidx.test.platform.app.InstrumentationRegistry
import dev.danielkindl.ocho.domain.model.Phase
import dev.danielkindl.ocho.domain.model.SessionSnapshot
import dev.danielkindl.ocho.domain.model.SessionStatus
import dev.danielkindl.ocho.domain.model.WorkoutMode
import org.junit.Assert.assertEquals
import org.junit.Test

/** The ongoing notification says how long the current step still takes. */
class SessionNotificationsTest {

    private val notifications =
        SessionNotifications(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test
    fun countIn_showsTheSecondsUntilTheStart() {
        val countIn = SessionSnapshot(
            mode = WorkoutMode.TABATA,
            status = SessionStatus.CountingDown,
            phase = Phase.PREPARE,
            totalDurationMillis = 240_000L,
        )

        assertEquals("0:03", textOf(countIn.copy(countdownSecondsRemaining = 3)))
        assertEquals("0:01", textOf(countIn.copy(countdownSecondsRemaining = 1)))
    }

    @Test
    fun runningWorkout_showsTheTimeLeftInThePhase() {
        val running = SessionSnapshot(
            mode = WorkoutMode.TABATA,
            status = SessionStatus.Running,
            phase = Phase.WORK,
            remainingInPhaseMillis = 75_000L,
            totalDurationMillis = 240_000L,
        )

        assertEquals("1:15", textOf(running))
    }

    private fun textOf(snapshot: SessionSnapshot): String =
        notifications.build(snapshot).extras.getCharSequence(Notification.EXTRA_TEXT).toString()
}
