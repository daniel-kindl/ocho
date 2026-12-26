package dev.danielkindl.ocho.data.repository

import dev.danielkindl.ocho.domain.model.BuiltInPresets
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.domain.model.WorkoutPreset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** One remembered workout for each mode, the latest first. */
class RecentWorkoutRepositoryImplTest {

    private fun workout(mode: WorkoutMode, minutes: Int, name: String = "") =
        WorkoutPreset(id = "any", name = name, mode = mode, totalMinutes = minutes, totalSeconds = 0)

    @Test
    fun `nothing is remembered before the first workout`() = runTest {
        assertTrue(RecentWorkoutRepositoryImpl(FakeDataStore()).getRecent().first().isEmpty())
    }

    @Test
    fun `the latest workout comes first and replaces the last of its mode`() = runTest {
        val repository = RecentWorkoutRepositoryImpl(FakeDataStore())
        repository.remember(workout(WorkoutMode.EMOM, minutes = 20))
        repository.remember(workout(WorkoutMode.AMRAP, minutes = 12))
        repository.remember(workout(WorkoutMode.EMOM, minutes = 10, name = "Morning"))

        assertEquals(
            listOf(
                Triple(WorkoutMode.EMOM, 10, "Morning"),
                Triple(WorkoutMode.AMRAP, 12, ""),
            ),
            repository.getRecent().first().map { Triple(it.mode, it.totalMinutes, it.name) },
        )
    }

    @Test
    fun `remembered workouts are not presets`() = runTest {
        val dataStore = FakeDataStore()
        RecentWorkoutRepositoryImpl(dataStore).remember(workout(WorkoutMode.EMOM, minutes = 20))

        val presets = WorkoutPresetRepositoryImpl(
            dataStore,
            BuiltInPresets(emptyList()),
        )
        assertTrue(presets.getPresets().first().isEmpty())
    }
}
