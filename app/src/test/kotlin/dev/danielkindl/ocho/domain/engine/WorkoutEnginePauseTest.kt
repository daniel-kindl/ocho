package dev.danielkindl.ocho.domain.engine

import dev.danielkindl.ocho.domain.model.AmrapConfig
import dev.danielkindl.ocho.domain.model.CustomConfig
import dev.danielkindl.ocho.domain.model.SessionStatus
import dev.danielkindl.ocho.domain.model.TabataConfig
import dev.danielkindl.ocho.domain.model.TabataEvent
import dev.danielkindl.ocho.domain.model.TabataPhase
import dev.danielkindl.ocho.domain.model.TimerConfig
import dev.danielkindl.ocho.domain.model.TimerEvent
import dev.danielkindl.ocho.domain.model.WorkoutPlan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A pause must survive a tick that was already on its way.
 *
 * The timing loop and the pause button run on different threads, so the loop can emit
 * one more tick just after the pause. Nothing ticks after that one, so a status it
 * overwrote would stay wrong until the user pressed the button again.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutEnginePauseTest {

    @Test
    fun `an EMOM stays paused after a late tick`() = runTest {
        val engine = FakeTimerEngine()
        val config = TimerConfig(intervalMillis = 60_000, totalDurationMillis = 120_000)
        assertStaysPaused(EmomWorkoutEngine(config, { engine }, backgroundScope), engine::tick)
    }

    @Test
    fun `an AMRAP stays paused after a late tick`() = runTest {
        val engine = FakeTimerEngine()
        val config = AmrapConfig(totalDurationMillis = 60_000)
        assertStaysPaused(AmrapWorkoutEngine(config, { engine }, backgroundScope), engine::tick)
    }

    @Test
    fun `a Tabata stays paused after a late tick`() = runTest {
        val engine = FakeTabataEngine()
        val config = TabataConfig(workMillis = 20_000, restMillis = 10_000, totalDurationMillis = 60_000)
        assertStaysPaused(TabataWorkoutEngine(config, { engine }, backgroundScope), engine::tick)
    }

    @Test
    fun `a Custom Timer stays paused after a late tick`() = runTest {
        val engine = FakeTabataEngine()
        val config = CustomConfig(setCount = 2, workMillis = 20_000, restMillis = 10_000)
        assertStaysPaused(CustomWorkoutEngine(config, { engine }, backgroundScope), engine::tick)
    }

    private suspend fun TestScope.assertStaysPaused(
        engine: WorkoutEngine,
        tick: suspend (elapsedMillis: Long) -> Unit,
    ) {
        engine.start()
        runCurrent()
        tick(1_000)
        runCurrent()
        assertEquals(SessionStatus.Running, engine.snapshots.value.status)

        engine.pause()
        tick(1_100)
        runCurrent()
        assertEquals(SessionStatus.Paused, engine.snapshots.value.status)

        engine.resume()
        tick(1_200)
        runCurrent()
        assertEquals(SessionStatus.Running, engine.snapshots.value.status)
        assertEquals(1_200L, engine.snapshots.value.elapsedMillis)
    }

    private class FakeTimerEngine : TimerEngine {
        override val events = MutableSharedFlow<TimerEvent>()

        suspend fun tick(elapsedMillis: Long) = events.emit(
            TimerEvent.Tick(
                elapsedMillis = elapsedMillis,
                remainingInInterval = 60_000 - elapsedMillis,
                currentInterval = 1,
                totalIntervals = 2,
            ),
        )

        override fun start(config: TimerConfig) = Unit
        override fun pause() = Unit
        override fun resume() = Unit
        override fun stop() = Unit
    }

    private class FakeTabataEngine : TabataEngine {
        override val events = MutableSharedFlow<TabataEvent>()

        suspend fun tick(elapsedMillis: Long) = events.emit(
            TabataEvent.Tick(
                phase = TabataPhase.Work,
                remainingInPhaseMillis = 20_000 - elapsedMillis,
                elapsedMillis = elapsedMillis,
                currentRound = 1,
                totalRounds = 2,
            ),
        )

        override fun start(config: TabataConfig) = Unit
        override fun start(plan: WorkoutPlan) = Unit
        override fun pause() = Unit
        override fun resume() = Unit
        override fun stop() = Unit
    }
}
