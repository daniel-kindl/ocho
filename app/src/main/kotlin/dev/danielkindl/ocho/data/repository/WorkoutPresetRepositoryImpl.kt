package dev.danielkindl.ocho.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.danielkindl.ocho.domain.model.BuiltInPresets
import dev.danielkindl.ocho.domain.model.WorkoutPreset
import dev.danielkindl.ocho.domain.repository.WorkoutPresetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * DataStore-backed [WorkoutPresetRepository]; persistence details live in
 * [JsonListDataStore], which needed no changes to serve every mode.
 *
 * [builtIn] presets are merged in on read and never written. That keeps the store
 * holding only what the user saved, so a build that ships presets cannot leave them
 * behind on a device that later moves to one that does not.
 */
class WorkoutPresetRepositoryImpl @Inject constructor(
    dataStore: DataStore<Preferences>,
    private val builtIn: BuiltInPresets,
) : WorkoutPresetRepository {

    private val store = workoutPresetStore(dataStore, key = "workout_presets")

    // Built-ins lead, so the presets a tester wants sit at the top of the list and the
    // user's own presets keep their save order after them.
    override fun getPresets(): Flow<List<WorkoutPreset>> =
        store.observe().map { stored -> builtIn.presets + stored }

    override suspend fun savePreset(preset: WorkoutPreset) = store.upsert(preset)

    override suspend fun deletePreset(id: String) = store.delete(id)
}
