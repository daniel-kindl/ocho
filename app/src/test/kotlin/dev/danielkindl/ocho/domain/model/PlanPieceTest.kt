package dev.danielkindl.ocho.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What the session screen tells the athlete about the rest of the workout. */
class PlanPieceTest {

    private val custom = SessionRequest.Custom(
        CustomConfig(setCount = 3, workMillis = 20_000L, restMillis = 10_000L),
    ).toPlan()

    @Test
    fun `work is followed by its rest, and rest by the next work`() {
        assertEquals(PlannedSegment(Phase.REST, 10_000L), custom.segmentAfter(Phase.WORK, round = 1))
        assertEquals(PlannedSegment(Phase.WORK, 20_000L), custom.segmentAfter(Phase.REST, round = 2))
    }

    @Test
    fun `nothing follows the last work phase`() {
        assertNull(custom.segmentAfter(Phase.WORK, round = 3))
    }

    @Test
    fun `an unbroken workout has nothing next in any round`() {
        val emom = SessionRequest.Emom(TimerConfig(60_000L, 600_000L)).toPlan()

        assertNull(emom.segmentAfter(Phase.WORK, round = 1))
        assertNull(emom.segmentAfter(Phase.WORK, round = 4))
    }

    @Test
    fun `an EMOM is cut into its intervals, with a shorter last one`() {
        val emom = SessionRequest.Emom(TimerConfig(20_000L, 65_000L)).toPlan()

        assertEquals(listOf(20_000L, 20_000L, 20_000L, 5_000L), emom.pieces().map { it.durationMillis })
    }

    @Test
    fun `an AMRAP is one piece`() {
        assertEquals(1, SessionRequest.Amrap(AmrapConfig(60_000L)).toPlan().pieces().size)
    }

    @Test
    fun `a Tabata that overruns counts down to its real end`() {
        val tabata = SessionRequest.Tabata(TabataConfig(20_000L, 10_000L, totalDurationMillis = 40_000L)).toPlan()

        assertEquals(50_000L, tabata.runningMillis)
    }
}
