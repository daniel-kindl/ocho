package dev.danielkindl.ocho.ui.text

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.danielkindl.ocho.R
import dev.danielkindl.ocho.core.format.formatCountdown
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.ui.setup.WorkoutSetupUiState

private const val MILLIS_PER_MINUTE = 60_000L
private const val MILLIS_PER_SECOND = 1_000L

/** The full name of a mode, for a title. */
@StringRes
fun WorkoutMode.titleRes(): Int = when (this) {
    WorkoutMode.EMOM -> R.string.mode_emom_title
    WorkoutMode.TABATA -> R.string.mode_tabata_title
    WorkoutMode.AMRAP -> R.string.mode_amrap_title
    WorkoutMode.CUSTOM -> R.string.mode_custom_title
}

/** The name of a mode where space is short. */
@StringRes
fun WorkoutMode.shortTitleRes(): Int =
    if (this == WorkoutMode.CUSTOM) R.string.mode_custom_short else titleRes()

/** What a workout is called until the user names it, e.g. `Tabata 20/10`. */
@Composable
fun WorkoutSetupUiState.nameText(): String =
    stringResource(R.string.workout_name, stringResource(mode.shortTitleRes()), effortText(short = true))

/** One line that tells a workout apart from the others, e.g. `8 × 0:20/0:10 · 4:00`. */
@Composable
fun WorkoutSetupUiState.summaryText(): String {
    val shape = if (mode == WorkoutMode.AMRAP) {
        stringResource(mode.shortTitleRes())
    } else {
        stringResource(R.string.workout_times, roundCount, effortText(short = false))
    }
    return stringResource(R.string.workout_with_total, shape, runningMillis.formatCountdown())
}

/** The rounds and the total time, e.g. `8 rounds · 4:00`. An AMRAP has only its time. */
@Composable
fun WorkoutSetupUiState.lengthText(): String {
    val total = runningMillis.formatCountdown()
    if (mode == WorkoutMode.AMRAP) return total
    return stringResource(R.string.workout_with_total, roundsText(), total)
}

/** The rounds, called sets in a Custom Timer. */
@Composable
fun WorkoutSetupUiState.roundsText(): String = pluralStringResource(
    if (mode == WorkoutMode.CUSTOM) R.plurals.session_set_count else R.plurals.session_round_count,
    roundCount,
    roundCount,
)

/**
 * The durations of one round.
 *
 * @param short writes a work and a rest below a minute as `20/10`, the way athletes do.
 */
@Composable
private fun WorkoutSetupUiState.effortText(short: Boolean): String {
    val rest = restMillis
    return when {
        mode == WorkoutMode.EMOM -> intervalMillis.formatCountdown()
        mode == WorkoutMode.AMRAP -> totalDurationMillis.formatCountdown()
        rest == 0L -> workMillis.formatCountdown()
        short && workMillis < MILLIS_PER_MINUTE && rest < MILLIS_PER_MINUTE -> stringResource(
            R.string.workout_pair,
            (workMillis / MILLIS_PER_SECOND).toString(),
            (rest / MILLIS_PER_SECOND).toString(),
        )
        else -> stringResource(
            R.string.workout_pair,
            workMillis.formatCountdown(),
            rest.formatCountdown(),
        )
    }
}
