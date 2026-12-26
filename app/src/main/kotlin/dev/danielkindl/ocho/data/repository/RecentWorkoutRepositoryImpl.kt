package dev.danielkindl.ocho.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.danielkindl.ocho.domain.model.WorkoutPreset
import dev.danielkindl.ocho.domain.repository.RecentWorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * DataStore-backed [RecentWorkoutRepository].
 *
 * The mode is the identity, so a new workout replaces the last one of its mode. The store
 * appends what it replaces, so the latest is at its end.
 */
class RecentWorkoutRepositoryImpl @Inject constructor(
    dataStore: DataStore<Preferences>,
) : RecentWorkoutRepository {

    private val store = workoutPresetStore(dataStore, key = "recent_workouts")

    override fun getRecent(): Flow<List<WorkoutPreset>> = store.observe().map { it.asReversed() }

    override suspend fun remember(workout: WorkoutPreset) =
        store.upsert(workout.copy(id = workout.mode.name))
}
