package dev.danielkindl.ocho.core

import dev.danielkindl.ocho.domain.engine.TimerEngineImpl
import dev.danielkindl.ocho.domain.model.TimerConfig
import dev.danielkindl.ocho.domain.model.TimerEvent
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Tests for [SystemClock], the clock that real sessions run on.
 *
 * The other engine tests supply a fake [Clock], so they cannot see which time source
 * production uses. Here only Android's elapsed realtime follows the virtual time, and
 * the wall clock does not, as when the device corrects its time during a workout.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SystemClockTest {

    @Before
    fun setUp() = mockkStatic(android.os.SystemClock::class)

    @After
    fun tearDown() = unmockkStatic(android.os.SystemClock::class)

    @Test
    fun `a workout follows elapsed realtime, not the wall clock`() = runTest {
        every { android.os.SystemClock.elapsedRealtime() } answers { testScheduler.currentTime }
        val engine = TimerEngineImpl(SystemClock(), this)
        val events = mutableListOf<TimerEvent>()
        val job = launch { engine.events.toList(events) }

        engine.start(TimerConfig(intervalMillis = 1_000, totalDurationMillis = 3_000))
        advanceTimeBy(3_100)

        engine.stop()
        job.cancel()

        assertEquals(
            listOf(1, 2, 3),
            events.filterIsInstance<TimerEvent.IntervalCompleted>().map { it.intervalNumber },
        )
        assertEquals(1, events.count { it is TimerEvent.WorkoutCompleted })
    }
}
