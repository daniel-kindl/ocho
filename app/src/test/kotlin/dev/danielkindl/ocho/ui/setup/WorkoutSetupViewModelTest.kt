package dev.danielkindl.ocho.ui.setup

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dev.danielkindl.ocho.data.repository.FakeDataStore
import dev.danielkindl.ocho.data.repository.RecentWorkoutRepositoryImpl
import dev.danielkindl.ocho.data.repository.WorkoutPresetRepositoryImpl
import dev.danielkindl.ocho.domain.model.BuiltInPresets
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.domain.model.WorkoutPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** What the setup screen does to the stored presets. */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutSetupViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val dataStore = SlowDataStore()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun repository(vararg builtIn: WorkoutPreset) =
        WorkoutPresetRepositoryImpl(dataStore, BuiltInPresets(builtIn.toList()))

    private fun viewModel(presets: WorkoutPresetRepositoryImpl, presetId: String? = null) =
        WorkoutSetupViewModel(
            presets,
            RecentWorkoutRepositoryImpl(dataStore),
            SavedStateHandle(mapOf("mode" to WorkoutMode.TABATA.name, "preset" to presetId)),
        )

    @Test
    fun `a delete is written although the screen closes at once`() = runTest(dispatcher) {
        val presets = repository().apply { savePreset(MINE) }
        val viewModel = viewModel(presets, MINE.id)

        viewModel.deletePreset()
        viewModel.viewModelScope.cancel()
        advanceUntilIdle()

        assertEquals(emptyList<WorkoutPreset>(), presets.getPresets().first())
    }

    @Test
    fun `a save is written although the screen closes at once`() = runTest(dispatcher) {
        val presets = repository()
        val viewModel = viewModel(presets)

        viewModel.savePreset(name = "New", fallbackName = "")
        viewModel.viewModelScope.cancel()
        advanceUntilIdle()

        assertEquals(listOf("New"), presets.getPresets().first().map { it.name })
    }

    @Test
    fun `another name makes a new preset`() = runTest(dispatcher) {
        val presets = repository().apply { savePreset(MINE) }

        viewModel(presets, MINE.id).savePreset(name = "Other", fallbackName = "")
        advanceUntilIdle()

        assertEquals(listOf("Mine", "Other"), presets.getPresets().first().map { it.name })
    }

    @Test
    fun `saving a preset of the build makes a new one`() = runTest(dispatcher) {
        val builtIn = MINE.copy(builtIn = true)
        val presets = repository(builtIn)

        viewModel(presets, MINE.id).savePreset(name = MINE.name, fallbackName = "")
        advanceUntilIdle()

        val stored = presets.getPresets().first()
        assertEquals(builtIn, stored.first())
        assertEquals(2, stored.map { it.id }.distinct().size)
    }

    /** Takes a moment to write, as a real disk does. */
    private class SlowDataStore : DataStore<Preferences> {
        private val store = FakeDataStore()
        override val data = store.data
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            delay(100)
            return store.updateData(transform)
        }
    }

    private companion object {
        val MINE = WorkoutPreset(
            id = "mine",
            name = "Mine",
            mode = WorkoutMode.TABATA,
            totalMinutes = 4,
            totalSeconds = 0,
            workSeconds = 20,
            restSeconds = 10,
        )
    }
}
