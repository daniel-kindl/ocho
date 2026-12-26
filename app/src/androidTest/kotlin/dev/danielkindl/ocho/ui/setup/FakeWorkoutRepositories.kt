package dev.danielkindl.ocho.ui.setup

import dev.danielkindl.ocho.domain.model.WorkoutPreset
import dev.danielkindl.ocho.domain.repository.RecentWorkoutRepository
import dev.danielkindl.ocho.domain.repository.WorkoutPresetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Presets in memory. */
internal class FakeWorkoutPresetRepository(vararg saved: WorkoutPreset) : WorkoutPresetRepository {
    val presets = MutableStateFlow(saved.toList())

    override fun getPresets(): Flow<List<WorkoutPreset>> = presets

    override suspend fun savePreset(preset: WorkoutPreset) {
        presets.value = presets.value.filterNot { it.id == preset.id } + preset
    }

    override suspend fun deletePreset(id: String) {
        presets.value = presets.value.filterNot { it.id == id }
    }
}

/** Last workouts in memory, the latest first. */
internal class FakeRecentWorkoutRepository(vararg started: WorkoutPreset) : RecentWorkoutRepository {
    val recent = MutableStateFlow(started.toList())

    override fun getRecent(): Flow<List<WorkoutPreset>> = recent

    override suspend fun remember(workout: WorkoutPreset) {
        recent.value = listOf(workout) + recent.value.filterNot { it.mode == workout.mode }
    }
}
