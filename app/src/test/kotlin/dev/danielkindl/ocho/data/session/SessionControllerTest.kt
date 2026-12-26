package dev.danielkindl.ocho.data.session

import dev.danielkindl.ocho.data.audio.AudioPlayer
import dev.danielkindl.ocho.data.feedback.FeedbackTrigger
import dev.danielkindl.ocho.domain.engine.WorkoutEngine
import dev.danielkindl.ocho.domain.engine.WorkoutEngineFactory
import dev.danielkindl.ocho.domain.model.AmrapConfig
import dev.danielkindl.ocho.domain.model.Phase
import dev.danielkindl.ocho.domain.model.SessionCue
import dev.danielkindl.ocho.domain.model.SessionRequest
import dev.danielkindl.ocho.domain.model.SessionSnapshot
import dev.danielkindl.ocho.domain.model.SessionStatus
import dev.danielkindl.ocho.domain.model.UserSettings
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.domain.repository.SettingsRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Music is quiet while a cue plays and comes back after it, and counted rounds are kept. */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionControllerTest {

    private val audio = FakeAudioPlayer()
    private val service = FakeServiceLauncher()
    private val engine = FakeWorkoutEngine()

    @Test
    fun `music stays quiet until the finish tone is over`() = runTest {
        startWorkout()

        engine.cues.emit(SessionCue.Completed)
        runCurrent()

        assertTrue("the finish tone plays", audio.finishTonePlayed)
        advanceTimeBy(FINISH_TONE_MILLIS)
        assertTrue("music is quiet during the finish tone", audio.hasFocus)
    }

    @Test
    fun `music comes back after the finish tone`() = runTest {
        startWorkout()

        engine.cues.emit(SessionCue.Completed)
        advanceTimeBy(FOCUS_RETURNED_WITHIN_MILLIS)

        assertFalse(audio.hasFocus)
    }

    @Test
    fun `the service stops as soon as the workout is complete`() = runTest {
        startWorkout()

        engine.cues.emit(SessionCue.Completed)
        runCurrent()

        assertFalse(service.isRunning)
    }

    @Test
    fun `stopping a workout early gives music back at once`() = runTest {
        val controller = startWorkout()
        engine.cues.emit(SessionCue.IntervalBoundary)
        runCurrent()
        assertTrue(audio.hasFocus)

        controller.stop()

        assertFalse(audio.hasFocus)
        assertFalse(service.isRunning)
        assertEquals(SessionStatus.Stopped, controller.snapshot.value?.status)
    }

    @Test
    fun `a counted round survives the next tick of the engine`() = runTest {
        val controller = startWorkout()
        runCurrent()

        controller.countRound()
        controller.countRound()
        engine.snapshots.value = engine.snapshots.value.copy(elapsedMillis = 1_000L)
        runCurrent()

        assertEquals(1_000L, controller.snapshot.value?.elapsedMillis)
        assertEquals(2, controller.snapshot.value?.countedRounds)
    }

    @Test
    fun `a paused workout counts no rounds, and a new one starts at zero`() = runTest {
        val controller = startWorkout()
        runCurrent()
        controller.countRound()
        engine.snapshots.value = engine.snapshots.value.copy(status = SessionStatus.Paused)
        runCurrent()

        controller.countRound()
        assertEquals(1, controller.snapshot.value?.countedRounds)

        controller.start(SessionRequest.Amrap(AmrapConfig(totalDurationMillis = 60_000L)))
        assertEquals(0, controller.snapshot.value?.countedRounds)
    }

    /** Starts a workout and lets the count-in pass. */
    private fun TestScope.startWorkout(): SessionController {
        val settings = mockk<SettingsRepository> {
            every { getSettings() } returns flowOf(UserSettings(vibrationEnabled = false))
        }
        val controller = SessionController(
            engineFactory = object : WorkoutEngineFactory {
                override fun create(request: SessionRequest, scope: CoroutineScope): WorkoutEngine = engine
            },
            feedbackTrigger = FeedbackTrigger(settings, mockk()),
            audioPlayer = audio,
            serviceLauncher = service,
            dispatcher = StandardTestDispatcher(testScheduler),
        )
        controller.start(SessionRequest.Amrap(AmrapConfig(totalDurationMillis = 60_000L)))
        advanceTimeBy(COUNT_IN_MILLIS)
        assertTrue("the workout runs after the count-in", engine.isStarted)
        return controller
    }

    private class FakeAudioPlayer : AudioPlayer {
        var hasFocus = false
        var finishTonePlayed = false

        override fun playIntervalBeep() = Unit
        override fun playCountdownBeep() = Unit
        override fun playCompletionSound() {
            finishTonePlayed = true
        }

        override fun playWorkStartBeep() = Unit
        override fun playRestStartBeep() = Unit
        override fun requestAudioFocus() {
            hasFocus = true
        }

        override fun abandonAudioFocus() {
            hasFocus = false
        }

        override fun release() = Unit
    }

    private class FakeServiceLauncher : SessionServiceLauncher {
        var isRunning = false

        override fun start() {
            isRunning = true
        }

        override fun stop() {
            isRunning = false
        }
    }

    private class FakeWorkoutEngine : WorkoutEngine {
        var isStarted = false

        override val snapshots = MutableStateFlow(
            SessionSnapshot(WorkoutMode.AMRAP, SessionStatus.Running, Phase.WORK)
        )
        override val cues = MutableSharedFlow<SessionCue>()

        override fun start() {
            isStarted = true
        }

        override fun pause() = Unit
        override fun resume() = Unit
        override fun stop() = Unit
    }

    private companion object {
        /** The three second count-in and a little more. */
        const val COUNT_IN_MILLIS = 3_100L

        /** How long `ToneAudioPlayer` plays the finish tone. */
        const val FINISH_TONE_MILLIS = 600L

        const val FOCUS_RETURNED_WITHIN_MILLIS = 2_000L
    }
}
