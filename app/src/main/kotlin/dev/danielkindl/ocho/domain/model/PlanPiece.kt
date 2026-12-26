package dev.danielkindl.ocho.domain.model

/**
 * One piece of the progress strip.
 *
 * @property phase what the athlete does in it.
 * @property durationMillis how long it runs, which sets its width.
 */
data class PlanPiece(val phase: Phase, val durationMillis: Long)

/** How long the segments really run. A Tabata can overrun its configured total. */
val WorkoutPlan.runningMillis: Long
    get() = segments.sumOf { it.durationMillis }

/**
 * The workout cut at every place the athlete hears a cue.
 *
 * An EMOM is one work segment, but its rounds are what the athlete counts, so the
 * segment is cut at its interval beeps. A last partial interval stays shorter.
 */
fun WorkoutPlan.pieces(): List<PlanPiece> = segments.flatMap { segment ->
    val every = segment.boundaryEveryMillis
    if (every <= 0L) {
        listOf(PlanPiece(segment.phase, segment.durationMillis))
    } else {
        (0L until segment.durationMillis step every).map { start ->
            PlanPiece(segment.phase, minOf(every, segment.durationMillis - start))
        }
    }
}

/**
 * The segment that follows the running one, or null in the last.
 *
 * Found by phase and round rather than by elapsed time. Both come from the same
 * snapshot as the clock, so the line can never name the phase that already runs.
 *
 * @param phase the running phase.
 * @param round the running round, counted from 1. A rest belongs to the round before it.
 */
fun WorkoutPlan.segmentAfter(phase: Phase, round: Int): PlannedSegment? {
    val current = segments.withIndex().filter { it.value.phase == phase }.getOrNull(round - 1)
    return current?.let { segments.getOrNull(it.index + 1) }
}
