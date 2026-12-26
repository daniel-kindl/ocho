package dev.danielkindl.ocho.ui.setup

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.domain.model.WorkoutPreset
import dev.danielkindl.ocho.domain.repository.RecentWorkoutRepository
import dev.danielkindl.ocho.domain.repository.WorkoutPresetRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

/**
 * Drives the setup screen for whichever mode it was opened with.
 *
 * One view model for all modes, replacing the near-identical EMOM and Tabata pair.
 * The mode arrives as a navigation argument and never changes for the lifetime of
 * the screen, so it is read once rather than held as mutable state.
 *
 * Opens with the preset named in the route, or else with the last workout of the mode.
 */
@HiltViewModel
class WorkoutSetupViewModel @Inject constructor(
    private val presetRepository: WorkoutPresetRepository,
    private val recentRepository: RecentWorkoutRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val mode: WorkoutMode =
        WorkoutMode.valueOf(checkNotNull(savedStateHandle["mode"]))

    private val _uiState = MutableStateFlow(WorkoutSetupUiState.initial(mode))

    /** The workout as it is set now. */
    val uiState: StateFlow<WorkoutSetupUiState> = _uiState.asStateFlow()

    private val _openedPreset = MutableStateFlow<WorkoutPreset?>(null)

    /** The preset this screen was opened with or has saved, or null for a new timer. */
    val openedPreset: StateFlow<WorkoutPreset?> = _openedPreset.asStateFlow()

    /** Where the first values came from. Its name holds for as long as they do. */
    private var source: WorkoutPreset? = null

    init {
        val presetId: String? = savedStateHandle["preset"]
        viewModelScope.launch {
            val preset = presetId?.let { id -> presetRepository.getPresets().first().find { it.id == id } }
            _openedPreset.value = preset
            source = preset ?: recentRepository.getRecent().first().find { it.mode == mode }
            source?.let { workout -> _uiState.value = workout.toSetupState() }
        }
    }

    /** Moves [field] by [steps] of its size, up or down. */
    fun step(field: SetupField, steps: Int) = _uiState.update { it.stepped(field, steps) }

    /** Sets [field] to exactly [seconds]. */
    fun setSeconds(field: SetupField, seconds: Int) = _uiState.update { it.withSeconds(field, seconds) }

    /** Adds [change] rounds, or takes them away. */
    fun changeRounds(change: Int) = _uiState.update { it.withRounds(it.roundCount + change) }

    /** Remembers the workout that starts now, for Home and for the next visit here. */
    fun rememberStart() {
        val state = _uiState.value
        val name = source?.takeIf { it.toSetupState() == state }?.name.orEmpty()
        write { recentRepository.remember(state.toPreset(id = mode.name, name = name, fallbackName = "")) }
    }

    /**
     * Saves the workout under [name], falling back to the generated name if blank.
     *
     * Under its old name, the preset that is open is changed. Any other name makes a new
     * one, and so does every save of a preset that came with the build.
     */
    fun savePreset(name: String, fallbackName: String) {
        val new = _uiState.value.toPreset(
            id = UUID.randomUUID().toString(),
            name = name,
            fallbackName = fallbackName,
        )
        val opened = _openedPreset.value?.takeIf { !it.builtIn && it.name == new.name }
        val preset = if (opened == null) new else new.copy(id = opened.id)
        _openedPreset.value = preset
        source = preset
        write { presetRepository.savePreset(preset) }
    }

    /** Deletes the preset that is open. The workout stays as it is set. */
    fun deletePreset() {
        val preset = _openedPreset.value ?: return
        _openedPreset.value = null
        source = null
        write { presetRepository.deletePreset(preset.id) }
    }

    /** Runs [block] to its end, also when the screen closes and takes this scope with it. */
    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { withContext(NonCancellable) { block() } }
    }
}
