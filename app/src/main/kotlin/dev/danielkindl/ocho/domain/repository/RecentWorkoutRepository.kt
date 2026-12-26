package dev.danielkindl.ocho.domain.repository

import dev.danielkindl.ocho.domain.model.WorkoutPreset
import kotlinx.coroutines.flow.Flow

/**
 * Remembers the last workout started in each mode.
 *
 * Home offers the latest one again, and a setup screen opens with the last values of its
 * own mode.
 */
interface RecentWorkoutRepository {

    /** Emits at most one workout for each mode, the latest first, and again on every start. */
    fun getRecent(): Flow<List<WorkoutPreset>>

    /**
     * Puts [workout] first, in place of the previous one of its mode.
     *
     * Its name is empty unless it came unchanged from a named preset.
     */
    suspend fun remember(workout: WorkoutPreset)
}
