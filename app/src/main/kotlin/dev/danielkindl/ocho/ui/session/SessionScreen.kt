package dev.danielkindl.ocho.ui.session

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.danielkindl.ocho.R
import dev.danielkindl.ocho.core.format.formatCountdown
import dev.danielkindl.ocho.core.format.formatElapsed
import dev.danielkindl.ocho.domain.model.Phase
import dev.danielkindl.ocho.domain.model.SessionSnapshot
import dev.danielkindl.ocho.domain.model.SessionStatus
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.domain.model.WorkoutPlan
import dev.danielkindl.ocho.domain.model.segmentAfter
import dev.danielkindl.ocho.ui.components.PhaseClock
import dev.danielkindl.ocho.ui.components.PhaseLabel
import dev.danielkindl.ocho.ui.components.PhaseScaffold
import dev.danielkindl.ocho.ui.components.PrimarySessionControl
import dev.danielkindl.ocho.ui.components.SecondarySessionControl
import dev.danielkindl.ocho.ui.components.SessionControlRow
import dev.danielkindl.ocho.ui.components.SessionLayout
import dev.danielkindl.ocho.ui.components.SessionLifecycleScaffold
import dev.danielkindl.ocho.ui.components.SessionProgress
import dev.danielkindl.ocho.ui.theme.PhaseTheme

/**
 * A running session, of any mode.
 *
 * Replaces the separate EMOM and Tabata session screens. Nothing here is
 * mode-specific: everything the screen draws comes from [SessionSnapshot], and the
 * phase colour, label and clock are already derived from it. The two screens had
 * become copies of each other once v3.1.0 moved session ownership into the
 * controller.
 *
 * The full-bleed phase colour is the primary information channel. Work and rest
 * differ by lightness as well as hue, so the distinction survives with no colour
 * vision at all, and the uppercase label carries the same information redundantly.
 *
 * @param onSessionFinished invoked on an explicit stop, not on completion, which
 *   shows its own summary first.
 */
@Composable
fun SessionScreen(
    onSessionFinished: () -> Unit,
    viewModel: SessionViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    SessionLifecycleScaffold(
        status = state.status,
        onSessionFinished = onSessionFinished,
        onStopSession = viewModel::stopSession,
    ) { onRequestExit ->
        PhaseScaffold(phase = state.phase) { theme ->
            when (state.status) {
                SessionStatus.CountingDown -> PrepareContent(
                    secondsRemaining = state.countdownSecondsRemaining,
                    onPlate = theme.onPlate,
                    onStop = onRequestExit,
                )

                SessionStatus.Completed -> CompleteContent(
                    state = state,
                    onPlate = theme.onPlate,
                    onDone = onSessionFinished,
                )

                else -> RunningContent(
                    state = state,
                    plan = viewModel.plan,
                    theme = theme,
                    actions = SessionActions(
                        onPause = viewModel::pauseSession,
                        onResume = viewModel::resumeSession,
                        onStop = onRequestExit,
                        onCountRound = viewModel::countRound,
                    ),
                )
            }
        }
    }
}

@Composable
private fun PrepareContent(secondsRemaining: Int, onPlate: Color, onStop: () -> Unit) {
    SessionLayout(
        label = { PhaseLabel(stringResource(R.string.phase_prepare), onPlate) },
        controls = {
            SecondarySessionControl(
                label = stringResource(R.string.action_stop),
                onPlate = onPlate,
                onClick = onStop,
                icon = painterResource(R.drawable.ic_square),
            )
        },
    ) {
        PhaseClock(secondsRemaining.toString(), onPlate)
    }
}

@Composable
private fun CompleteContent(state: SessionSnapshot, onPlate: Color, onDone: () -> Unit) {
    SessionLayout(
        label = { PhaseLabel(stringResource(R.string.phase_complete), onPlate) },
        controls = {
            SecondarySessionControl(
                label = stringResource(R.string.action_done),
                onPlate = onPlate,
                onClick = onDone,
            )
        },
    ) {
        PhaseClock(state.elapsedMillis.formatElapsed(), onPlate)
        // An AMRAP has only the rounds the athlete counted. None is left out rather
        // than shown as zero, since not everyone counts them here.
        val rounds = if (state.mode == WorkoutMode.AMRAP) state.countedRounds else state.totalRounds
        if (rounds > 0) {
            ReadoutLine(
                text = pluralStringResource(
                    if (state.mode == WorkoutMode.CUSTOM) {
                        R.plurals.session_set_count
                    } else {
                        R.plurals.session_round_count
                    },
                    rounds,
                    rounds,
                ),
                color = onPlate,
                style = MaterialTheme.typography.headlineMedium,
            )
        }
    }
}

/**
 * What the athlete can do in a running session.
 *
 * @property onPause freezes the workout.
 * @property onResume continues it.
 * @property onStop asks to end it.
 * @property onCountRound counts one more round of an AMRAP.
 */
internal class SessionActions(
    val onPause: () -> Unit,
    val onResume: () -> Unit,
    val onStop: () -> Unit,
    val onCountRound: () -> Unit,
)

/** The running or paused session. Internal so that its layout can be tested. */
@Composable
internal fun RunningContent(
    state: SessionSnapshot,
    plan: WorkoutPlan,
    theme: PhaseTheme,
    actions: SessionActions,
) {
    val isPaused = state.status == SessionStatus.Paused
    val phaseName = stringResource(state.phase.nameRes())

    SessionLayout(
        label = {
            PhaseLabel(
                if (isPaused) stringResource(R.string.phase_paused, phaseName) else phaseName,
                theme.onPlate,
            )
        },
        progress = {
            SessionProgress(
                plan = plan,
                elapsedMillis = state.elapsedMillis,
                onPlate = theme.onPlate,
                modifier = Modifier.padding(top = 8.dp),
            )
        },
        controls = { RunningControls(state, theme, actions) },
    ) { hasRoom ->
        PhaseClock(state.remainingInPhaseMillis.formatCountdown(), theme.onPlate)
        RoundLine(state, theme.onPlate)
        val next = plan.segmentAfter(state.phase, state.currentRound)
        if (hasRoom && next != null) {
            ReadoutLine(
                text = stringResource(
                    R.string.session_next,
                    stringResource(next.phase.nameRes()).lowercase(),
                    next.durationMillis.formatCountdown(),
                ),
                color = theme.onPlate,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

/**
 * Pause is the large control, except in a running AMRAP.
 *
 * There the athlete counts a round every minute or so and hardly ever pauses, so the
 * control that is hit without looking counts the round.
 */
@Composable
private fun RunningControls(
    state: SessionSnapshot,
    theme: PhaseTheme,
    actions: SessionActions,
) {
    when {
        state.status == SessionStatus.Paused -> PrimarySessionControl(
            label = stringResource(R.string.action_resume),
            icon = painterResource(R.drawable.ic_play),
            theme = theme,
            onClick = actions.onResume,
        )

        state.mode == WorkoutMode.AMRAP -> {
            PrimarySessionControl(
                label = stringResource(R.string.session_count_round),
                icon = painterResource(R.drawable.ic_plus),
                theme = theme,
                onClick = actions.onCountRound,
            )
            SessionControlRow {
                StopOrPause(R.string.action_pause, theme, actions.onPause, Modifier.weight(1f))
                StopOrPause(R.string.action_stop, theme, actions.onStop, Modifier.weight(1f))
            }
            return
        }

        else -> PrimarySessionControl(
            label = stringResource(R.string.action_pause),
            icon = painterResource(R.drawable.ic_pause),
            theme = theme,
            onClick = actions.onPause,
        )
    }
    StopOrPause(R.string.action_stop, theme, actions.onStop)
}

@Composable
private fun StopOrPause(
    @StringRes label: Int,
    theme: PhaseTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecondarySessionControl(
        label = stringResource(label),
        onPlate = theme.onPlate,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun RoundLine(state: SessionSnapshot, onPlate: Color) {
    val text = when {
        state.mode == WorkoutMode.AMRAP -> pluralStringResource(
            R.plurals.session_round_count,
            state.countedRounds,
            state.countedRounds,
        )

        state.totalRounds > 0 -> stringResource(
            R.string.session_progress,
            stringResource(state.mode.progressUnitRes()),
            state.currentRound,
            state.totalRounds,
        )

        else -> return
    }
    ReadoutLine(text = text, color = onPlate, style = MaterialTheme.typography.headlineMedium)
}

@StringRes
private fun Phase.nameRes(): Int = when (this) {
    Phase.PREPARE -> R.string.phase_prepare
    Phase.WORK -> R.string.phase_work
    Phase.REST -> R.string.phase_rest
    Phase.COMPLETE -> R.string.phase_complete
}

private fun WorkoutMode.progressUnitRes(): Int =
    if (this == WorkoutMode.CUSTOM) R.string.session_set_unit else R.string.session_round_unit

/**
 * A line below the clock.
 *
 * Subordinate by size alone. Reduced opacity would take it below 4.5:1 on most plates.
 */
@Composable
private fun ReadoutLine(text: String, color: Color, style: TextStyle) {
    Text(
        text = text,
        style = style,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 8.dp),
    )
}
