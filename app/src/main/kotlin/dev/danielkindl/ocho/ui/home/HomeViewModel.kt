package dev.danielkindl.ocho.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.danielkindl.ocho.domain.model.WorkoutPreset
import dev.danielkindl.ocho.domain.repository.RecentWorkoutRepository
import dev.danielkindl.ocho.domain.repository.WorkoutPresetRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * What Home offers.
 *
 * @property last the last workout started, or null before the first one.
 * @property presets every saved workout, of all modes.
 */
data class HomeUiState(
    val last: WorkoutPreset?,
    val presets: List<WorkoutPreset>,
)

/** Drives Home: the last workout and the presets, each one tap from its start. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    presetRepository: WorkoutPresetRepository,
    private val recentRepository: RecentWorkoutRepository,
) : ViewModel() {

    /** Null until the store has been read, so that nobody sees the first start twice. */
    val uiState: StateFlow<HomeUiState?> =
        combine(recentRepository.getRecent(), presetRepository.getPresets()) { recent, presets ->
            HomeUiState(last = recent.firstOrNull(), presets = presets)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(SUBSCRIBE_TIMEOUT_MS), null)

    /** Remembers [workout], which starts now, as the last one. */
    fun rememberStart(workout: WorkoutPreset) {
        viewModelScope.launch { recentRepository.remember(workout) }
    }

    private companion object {
        const val SUBSCRIBE_TIMEOUT_MS = 5_000L
    }
}
