package dev.danielkindl.ocho.ui.setup

import dev.danielkindl.ocho.domain.model.AmrapConfig
import dev.danielkindl.ocho.domain.model.CustomConfig
import dev.danielkindl.ocho.domain.model.SessionRequest
import dev.danielkindl.ocho.domain.model.TabataConfig
import dev.danielkindl.ocho.domain.model.TimerConfig
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.domain.model.WorkoutPreset
import dev.danielkindl.ocho.domain.model.limitPresetName
import dev.danielkindl.ocho.domain.model.minutesSecondsToMillis
import dev.danielkindl.ocho.domain.model.runningMillis
import dev.danielkindl.ocho.domain.model.toPlan
import kotlin.math.abs

/** A duration the setup screen shows as a plate of its own. */
enum class SetupField {
    /** The effort: the work phase, the interval of an EMOM, or the whole AMRAP. */
    WORK,

    /** The rest phase of a Tabata or a Custom Timer. */
    REST,
}

/**
 * What the setup screen is set to, for every workout mode.
 *
 * Replaces the separate EMOM and Tabata setup states. All duration fields exist on
 * one type and each mode reads the subset it needs, which is what lets one screen
 * and one view model serve every mode. The alternative, a sealed state per mode,
 * would have pushed a `when` into every consumer for no benefit: the fields are
 * cheap and the pickers produce them all identically.
 *
 * Defaults are per-mode sensible: a 20 minute EMOM on the minute, 45s/15s Tabata
 * cycles, a 1 minute AMRAP. All startable without touching a picker.
 *
 * @property mode which workout is being configured. Fixed for the lifetime of the
 *   screen; changing mode means navigating to a different setup destination.
 * @property totalMinutes minutes component of the total duration. Read by all modes.
 * @property totalSeconds seconds component of the total duration. Read by all modes.
 * @property setCount number of Custom Timer work sets. Ignored elsewhere.
 * @property intervalMinutes minutes component of the EMOM interval. Ignored elsewhere.
 * @property intervalSeconds seconds component of the EMOM interval. Ignored elsewhere.
 * @property workMinutes minutes component of the Tabata work phase. Ignored elsewhere.
 * @property workSeconds seconds component of the Tabata work phase. Ignored elsewhere.
 * @property restMinutes minutes component of the Tabata rest phase. Ignored elsewhere.
 * @property restSeconds seconds component of the Tabata rest phase. Ignored elsewhere.
 */
data class WorkoutSetupUiState(
    val mode: WorkoutMode,
    val totalMinutes: Int = 20,
    val totalSeconds: Int = 0,
    val setCount: Int = 8,
    val intervalMinutes: Int = 1,
    val intervalSeconds: Int = 0,
    val workMinutes: Int = 0,
    val workSeconds: Int = 45,
    val restMinutes: Int = 0,
    val restSeconds: Int = 15,
) {
    /** Total duration in milliseconds, as the engines want it. All modes. */
    val totalDurationMillis: Long
        get() = if (mode == WorkoutMode.CUSTOM) {
            setCount * workMillis + (setCount - 1).coerceAtLeast(0) * restMillis
        } else {
            minutesSecondsToMillis(totalMinutes, totalSeconds)
        }

    /** EMOM interval length in milliseconds. */
    val intervalMillis: Long
        get() = minutesSecondsToMillis(intervalMinutes, intervalSeconds)

    /** Tabata work phase length in milliseconds. */
    val workMillis: Long
        get() = minutesSecondsToMillis(workMinutes, workSeconds)

    /** Tabata rest phase length in milliseconds. */
    val restMillis: Long
        get() = minutesSecondsToMillis(restMinutes, restSeconds)

    /**
     * Whether START may be enabled.
     *
     * Each mode validates only the fields it uses, so a leftover zero in an unused
     * picker cannot block a workout that does not read it.
     */
    val isValid: Boolean
        get() = totalDurationMillis > 0 && when (mode) {
            WorkoutMode.EMOM -> intervalMillis > 0
            WorkoutMode.TABATA -> workMillis > 0 && restMillis > 0
            WorkoutMode.AMRAP -> true
            WorkoutMode.CUSTOM -> setCount > 0 && workMillis > 0 && restMillis >= 0
        }

    /** True when an EMOM interval exceeds its total, so no interval events will fire. */
    val intervalExceedsTotal: Boolean
        get() = mode == WorkoutMode.EMOM && isValid && intervalMillis > totalDurationMillis

    /**
     * Rounds this configuration will run.
     *
     * Asks the plan rather than counting again. This screen used to derive the figure
     * from its own copy of each mode's rules, which meant the number under the pickers
     * and the number on the session screen agreed only by coincidence.
     *
     * Zero for a configuration that cannot start, since [toRequest] rejects one.
     */
    val roundCount: Int
        get() = if (isValid) toRequest().toPlan().totalRounds else 0

    /** How long the workout really runs. A Tabata can overrun its stored total. */
    val runningMillis: Long
        get() = if (isValid) toRequest().toPlan().runningMillis else 0L

    /** The plates of this mode, in running order. */
    val fields: List<SetupField>
        get() = when (mode) {
            WorkoutMode.EMOM, WorkoutMode.AMRAP -> listOf(SetupField.WORK)
            WorkoutMode.TABATA, WorkoutMode.CUSTOM -> listOf(SetupField.WORK, SetupField.REST)
        }

    /** The seconds [field] is set to. */
    fun secondsOf(field: SetupField): Int = when {
        field == SetupField.REST -> restMinutes * SECONDS_PER_MINUTE + restSeconds
        mode == WorkoutMode.EMOM -> intervalMinutes * SECONDS_PER_MINUTE + intervalSeconds
        mode == WorkoutMode.AMRAP -> totalMinutes * SECONDS_PER_MINUTE + totalSeconds
        else -> workMinutes * SECONDS_PER_MINUTE + workSeconds
    }

    /**
     * Sets [field] to [seconds] and keeps the number of rounds.
     *
     * Only a Custom Timer can go without rest, so everything else is at least a second.
     */
    fun withSeconds(field: SetupField, seconds: Int): WorkoutSetupUiState {
        val value = seconds.coerceIn(if (canBeZero(field)) 0 else 1, MAX_FIELD_SECONDS)
        if (value == secondsOf(field)) return this
        val minutes = value / SECONDS_PER_MINUTE
        val rest = value % SECONDS_PER_MINUTE
        val changed = when {
            field == SetupField.REST -> copy(restMinutes = minutes, restSeconds = rest)
            mode == WorkoutMode.EMOM -> copy(intervalMinutes = minutes, intervalSeconds = rest)
            mode == WorkoutMode.AMRAP -> copy(totalMinutes = minutes, totalSeconds = rest)
            else -> copy(workMinutes = minutes, workSeconds = rest)
        }
        return changed.withTotalOf(roundCount.coerceAtLeast(1))
    }

    /**
     * Moves [field] by [steps], up or down.
     *
     * Steps are 5 seconds below two minutes, 15 below five and 30 above, and land on
     * their multiples. A long duration is then a few taps away, and a value typed in
     * exactly is back on the grid after one.
     */
    fun stepped(field: SetupField, steps: Int): WorkoutSetupUiState {
        val current = secondsOf(field)
        var value = current
        repeat(abs(steps)) { value = if (steps > 0) stepUp(value) else stepDown(value) }
        // A shorter value typed in exactly stays: going down must never make it longer.
        val floor = if (canBeZero(field)) 0 else minOf(current, SMALL_STEP)
        return withSeconds(field, value.coerceAtLeast(floor))
    }

    /**
     * Sets the rounds, or the sets of a Custom Timer.
     *
     * The total stays what is stored, so a preset with a partial last round keeps it until
     * the rounds or the durations change.
     */
    fun withRounds(rounds: Int): WorkoutSetupUiState {
        // A preset from before rounds could be set may have more, and keeps them.
        val count = rounds.coerceIn(1, maxOf(MAX_ROUNDS, roundCount))
        return if (count == roundCount) this else withTotalOf(count)
    }

    /** Stores the total that [rounds] take at the current durations. */
    private fun withTotalOf(rounds: Int): WorkoutSetupUiState {
        val cycle = when (mode) {
            WorkoutMode.AMRAP -> return this
            WorkoutMode.CUSTOM -> return copy(setCount = rounds)
            WorkoutMode.EMOM -> secondsOf(SetupField.WORK)
            WorkoutMode.TABATA -> secondsOf(SetupField.WORK) + secondsOf(SetupField.REST)
        }
        val total = rounds * cycle
        return copy(totalMinutes = total / SECONDS_PER_MINUTE, totalSeconds = total % SECONDS_PER_MINUTE)
    }

    private fun canBeZero(field: SetupField): Boolean =
        mode == WorkoutMode.CUSTOM && field == SetupField.REST

    /**
     * Converts these picker values into the request the engines consume.
     *
     * The single point where setup meets the session layer, which is why
     * `SessionRequestCharacterizationTest` pins its output.
     */
    fun toRequest(): SessionRequest = when (mode) {
        WorkoutMode.EMOM -> SessionRequest.Emom(
            TimerConfig(
                intervalMillis = intervalMillis,
                totalDurationMillis = totalDurationMillis,
            )
        )

        WorkoutMode.TABATA -> SessionRequest.Tabata(
            TabataConfig(
                workMillis = workMillis,
                restMillis = restMillis,
                totalDurationMillis = totalDurationMillis,
            )
        )

        WorkoutMode.AMRAP -> SessionRequest.Amrap(
            AmrapConfig(totalDurationMillis = totalDurationMillis)
        )

        WorkoutMode.CUSTOM -> SessionRequest.Custom(
            CustomConfig(
                setCount = setCount,
                workMillis = workMillis,
                restMillis = restMillis,
            )
        )
    }

    /** Replaces the picker values with a saved preset's. */
    fun withPreset(preset: WorkoutPreset): WorkoutSetupUiState = copy(
        totalMinutes = preset.totalMinutes,
        totalSeconds = preset.totalSeconds,
        setCount = if (mode == WorkoutMode.CUSTOM) {
            preset.setCount.coerceIn(1, MAX_ROUNDS)
        } else {
            preset.setCount
        },
        intervalMinutes = preset.intervalMinutes,
        intervalSeconds = preset.intervalSeconds,
        workMinutes = preset.workMinutes,
        workSeconds = preset.workSeconds,
        restMinutes = preset.restMinutes,
        restSeconds = preset.restSeconds,
    )

    /** Captures the current pickers as a saveable preset under [name] and [id]. */
    fun toPreset(id: String, name: String, fallbackName: String): WorkoutPreset {
        val (presetTotalMinutes, presetTotalSeconds) = if (mode == WorkoutMode.CUSTOM) {
            totalDurationMillis.toPickerMinutesSeconds()
        } else {
            totalMinutes to totalSeconds
        }
        return WorkoutPreset(
            id = id,
            name = name.trim().limitPresetName().ifEmpty { fallbackName.limitPresetName() },
            mode = mode,
            totalMinutes = presetTotalMinutes,
            totalSeconds = presetTotalSeconds,
            setCount = setCount,
            intervalMinutes = intervalMinutes,
            intervalSeconds = intervalSeconds,
            workMinutes = workMinutes,
            workSeconds = workSeconds,
            restMinutes = restMinutes,
            restSeconds = restSeconds,
        )
    }

    private fun Long.toPickerMinutesSeconds(): Pair<Int, Int> {
        val totalSeconds = this / 1_000L
        return (totalSeconds / 60L).toInt() to (totalSeconds % 60L).toInt()
    }

    /** Factory for the mode-specific defaults shown when a setup screen opens. */
    companion object {
        /** Creates the mode-specific defaults shown when a setup screen opens. */
        fun initial(mode: WorkoutMode): WorkoutSetupUiState =
            WorkoutSetupUiState(mode = mode).let { state ->
                when (mode) {
                    WorkoutMode.AMRAP -> state.copy(totalMinutes = 1)
                    WorkoutMode.CUSTOM -> state.copy(workSeconds = 20, restSeconds = 10)
                    else -> state
                }
            }
    }
}

/** The setup state that runs this workout. */
fun WorkoutPreset.toSetupState(): WorkoutSetupUiState =
    WorkoutSetupUiState.initial(mode).withPreset(this)

private const val SECONDS_PER_MINUTE = 60
private const val MAX_ROUNDS = 99

/** 99:59, the longest time the exact entry can show. */
private const val MAX_FIELD_SECONDS = 5_999

private const val SMALL_STEP = 5
private const val MEDIUM_STEP = 15
private const val LARGE_STEP = 30
private const val MEDIUM_STEP_FROM = 120
private const val LARGE_STEP_FROM = 300

private fun stepAt(seconds: Int): Int = when {
    seconds < MEDIUM_STEP_FROM -> SMALL_STEP
    seconds < LARGE_STEP_FROM -> MEDIUM_STEP
    else -> LARGE_STEP
}

private fun stepUp(seconds: Int): Int = stepAt(seconds).let { (seconds / it + 1) * it }

private fun stepDown(seconds: Int): Int {
    if (seconds <= 0) return 0
    return stepAt(seconds - 1).let { (seconds - 1) / it * it }
}
