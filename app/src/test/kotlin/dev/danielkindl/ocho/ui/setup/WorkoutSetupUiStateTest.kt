package dev.danielkindl.ocho.ui.setup

import dev.danielkindl.ocho.domain.model.SessionRequest
import dev.danielkindl.ocho.domain.model.MAX_PRESET_NAME_LENGTH
import dev.danielkindl.ocho.domain.model.WorkoutMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ported from `SetupUiStateTest` and `TabataSetupUiStateTest`.
 *
 * Every expected value below is carried over unchanged from those two suites. Only
 * the constructor call moved, which is the whole point: a number that had to change
 * during the port would have been a regression rather than a test needing an update.
 */
class WorkoutSetupUiStateTest {

    private fun emom(
        totalMinutes: Int = 20,
        totalSeconds: Int = 0,
        intervalMinutes: Int = 1,
        intervalSeconds: Int = 0,
    ) = WorkoutSetupUiState(
        mode = WorkoutMode.EMOM,
        totalMinutes = totalMinutes,
        totalSeconds = totalSeconds,
        intervalMinutes = intervalMinutes,
        intervalSeconds = intervalSeconds,
    )

    private fun tabata(
        totalMinutes: Int = 20,
        totalSeconds: Int = 0,
        workMinutes: Int = 0,
        workSeconds: Int = 45,
        restMinutes: Int = 0,
        restSeconds: Int = 15,
    ) = WorkoutSetupUiState(
        mode = WorkoutMode.TABATA,
        totalMinutes = totalMinutes,
        totalSeconds = totalSeconds,
        workMinutes = workMinutes,
        workSeconds = workSeconds,
        restMinutes = restMinutes,
        restSeconds = restSeconds,
    )

    private fun amrap(totalMinutes: Int = 20, totalSeconds: Int = 0) = WorkoutSetupUiState(
        mode = WorkoutMode.AMRAP,
        totalMinutes = totalMinutes,
        totalSeconds = totalSeconds,
    )

    private fun custom(
        setCount: Int = 8,
        workSeconds: Int = 20,
        restSeconds: Int = 10,
    ) = WorkoutSetupUiState(
        mode = WorkoutMode.CUSTOM,
        setCount = setCount,
        workSeconds = workSeconds,
        restSeconds = restSeconds,
    )

    @Test
    fun `mode defaults use a one minute AMRAP`() {
        assertEquals(20, WorkoutSetupUiState.initial(WorkoutMode.EMOM).totalMinutes)
        assertEquals(1, WorkoutSetupUiState.initial(WorkoutMode.AMRAP).totalMinutes)
        assertEquals(60_000L, WorkoutSetupUiState.initial(WorkoutMode.AMRAP).totalDurationMillis)
    }

    // EMOM validation

    @Test
    fun `isValid is true for the default EMOM state`() {
        assertTrue(emom().isValid)
    }

    @Test
    fun `isValid is false when total duration is zero`() {
        assertFalse(emom(totalMinutes = 0, totalSeconds = 0).isValid)
    }

    @Test
    fun `isValid is false when interval is zero`() {
        assertFalse(emom(intervalMinutes = 0, intervalSeconds = 0).isValid)
    }

    @Test
    fun `intervalExceedsTotal is false when interval fits within total`() {
        assertFalse(emom(totalMinutes = 20, intervalMinutes = 1).intervalExceedsTotal)
    }

    @Test
    fun `intervalExceedsTotal is true when interval is longer than total`() {
        val state = emom(totalMinutes = 0, totalSeconds = 30, intervalMinutes = 1)
        assertTrue(state.intervalExceedsTotal)
    }

    @Test
    fun `intervalExceedsTotal is false when the state is otherwise invalid`() {
        // Zero interval makes isValid false, so intervalExceedsTotal must short-circuit to false
        // rather than reporting an interval/total comparison on a nonsensical config.
        val state = emom(totalMinutes = 20, intervalMinutes = 0, intervalSeconds = 0)
        assertFalse(state.intervalExceedsTotal)
    }

    @Test
    fun `intervalExceedsTotal is false outside EMOM`() {
        // Other modes have no interval, so the warning must never appear for them
        // even though the field still exists on the shared state.
        assertFalse(tabata().intervalExceedsTotal)
        assertFalse(amrap().intervalExceedsTotal)
    }

    // Tabata validation

    @Test
    fun `isValid is true for the default Tabata state`() {
        assertTrue(tabata().isValid)
    }

    @Test
    fun `isValid is false when Tabata total duration is zero`() {
        assertFalse(tabata(totalMinutes = 0, totalSeconds = 0).isValid)
    }

    @Test
    fun `isValid is false when work is zero`() {
        assertFalse(tabata(workMinutes = 0, workSeconds = 0).isValid)
    }

    @Test
    fun `isValid is false when rest is zero`() {
        assertFalse(tabata(restMinutes = 0, restSeconds = 0).isValid)
    }

    // AMRAP validation

    @Test
    fun `AMRAP validates only its total duration`() {
        // The interval, work and rest fields still hold their defaults here. AMRAP
        // reads none of them, so they must not affect whether START is enabled.
        assertTrue(amrap().isValid)
        assertFalse(amrap(totalMinutes = 0, totalSeconds = 0).isValid)
    }

    @Test
    fun `AMRAP reports no round count`() {
        // Its rounds are whatever the athlete manages, which the app cannot know.
        assertEquals(0, amrap().roundCount)
    }

    @Test
    fun `Custom Timer derives total duration and counts sets`() {
        val state = custom(setCount = 3, workSeconds = 10, restSeconds = 5)

        assertTrue(state.isValid)
        assertEquals(40_000L, state.totalDurationMillis)
        assertEquals(3, state.roundCount)
    }

    @Test
    fun `Custom Timer does not require a final rest`() {
        val state = custom(setCount = 1, workSeconds = 10, restSeconds = 0)

        assertTrue(state.isValid)
        assertEquals(10_000L, state.totalDurationMillis)
        assertEquals(1, state.roundCount)
    }

    // Characterization tables, ported verbatim

    @Test
    fun `EMOM round count over a table of configurations`() {
        // total, interval, expected rounds
        val cases = listOf(
            Triple(20 to 0, 1 to 0, 20),   // the canonical EMOM
            Triple(10 to 0, 0 to 30, 20),  // sub-minute intervals
            Triple(5 to 0, 2 to 0, 3),     // rounds up: a partial final interval still beeps
            Triple(1 to 0, 1 to 0, 1),     // interval equal to total
            Triple(0 to 45, 0 to 15, 3),   // seconds only
        )

        cases.forEach { (total, interval, expected) ->
            val state = emom(
                totalMinutes = total.first,
                totalSeconds = total.second,
                intervalMinutes = interval.first,
                intervalSeconds = interval.second,
            )
            assertEquals("total=$total interval=$interval", expected, state.roundCount)
        }
    }

    @Test
    fun `EMOM round count is zero when the configuration is invalid`() {
        assertEquals(0, emom(totalMinutes = 0, totalSeconds = 0).roundCount)
        assertEquals(0, emom(intervalMinutes = 0, intervalSeconds = 0).roundCount)
    }

    @Test
    fun `Tabata round count over a table of configurations`() {
        // total, work, rest, expected rounds. A round is one work phase, and the
        // engine never cuts a phase short, so the count rounds up.
        val cases = listOf(
            // 20min of 45s/15s cycles: 60s per cycle, so 20 rounds
            listOf(20, 0, 0, 45, 0, 15) to 20,
            // classic Tabata: 4min of 20/10, 30s per cycle, 8 rounds
            listOf(4, 0, 0, 20, 0, 10) to 8,
            // uneven: 1min of 40/20 is exactly 1 cycle
            listOf(1, 0, 0, 40, 0, 20) to 1,
            // partial final cycle still counts as a round
            listOf(1, 30, 0, 40, 0, 20) to 2,
        )

        cases.forEach { (input, expected) ->
            val state = tabata(
                totalMinutes = input[0], totalSeconds = input[1],
                workMinutes = input[2], workSeconds = input[3],
                restMinutes = input[4], restSeconds = input[5],
            )
            assertEquals("input=$input", expected, state.roundCount)
        }
    }

    @Test
    fun `millisecond conversion over a table of configurations`() {
        val state = WorkoutSetupUiState(
            mode = WorkoutMode.TABATA,
            totalMinutes = 20, totalSeconds = 30,
            intervalMinutes = 1, intervalSeconds = 5,
            workMinutes = 1, workSeconds = 5,
            restMinutes = 0, restSeconds = 15,
        )
        assertEquals(1_230_000L, state.totalDurationMillis)
        assertEquals(65_000L, state.intervalMillis)
        assertEquals(65_000L, state.workMillis)
        assertEquals(15_000L, state.restMillis)
    }

    @Test
    fun `toRequest reaches the values SessionRequestCharacterizationTest pins`() {
        // Closes the loop on the Part 0 seam test, which pins the boundary type but
        // constructs it directly. These are the same expected numbers, arrived at
        // through the unified setup state instead.
        val emomRequest = emom(
            totalMinutes = 20, totalSeconds = 0,
            intervalMinutes = 1, intervalSeconds = 30,
        ).toRequest() as SessionRequest.Emom
        assertEquals(1_200_000L, emomRequest.config.totalDurationMillis)
        assertEquals(90_000L, emomRequest.config.intervalMillis)

        val tabataRequest = tabata(
            totalMinutes = 20, totalSeconds = 0,
            workSeconds = 45, restSeconds = 15,
        ).toRequest() as SessionRequest.Tabata
        assertEquals(1_200_000L, tabataRequest.config.totalDurationMillis)
        assertEquals(45_000L, tabataRequest.config.workMillis)
        assertEquals(15_000L, tabataRequest.config.restMillis)

        val amrapRequest = amrap(totalMinutes = 20).toRequest() as SessionRequest.Amrap
        assertEquals(1_200_000L, amrapRequest.config.totalDurationMillis)
    }

    @Test
    fun `a preset round-trips through the setup state`() {
        val original = tabata(totalMinutes = 4, workSeconds = 20, restSeconds = 10)
        val preset = original.toPreset(
            id = "1",
            name = "",
            fallbackName = "4min / 20s work / 10s rest",
        )

        // A blank name falls back to the generated one rather than saving an unlabelled preset.
        assertEquals("4min / 20s work / 10s rest", preset.name)
        assertEquals(original, tabata().withPreset(preset))
    }

    @Test
    fun `preset names preserve special characters and are capped without splitting emoji`() {
        val specialCharacters = "!@#$%^&*()[]{}<>/?\\|~\"'… 🙂"
        val specialPreset = emom().toPreset(
            id = "special",
            name = "  $specialCharacters  ",
            fallbackName = "fallback",
        )
        assertEquals(specialCharacters, specialPreset.name)

        val emojiName = "🙂".repeat(MAX_PRESET_NAME_LENGTH + 10)
        val emojiPreset = emom().toPreset(id = "emoji", name = emojiName, fallbackName = "fallback")

        assertEquals(MAX_PRESET_NAME_LENGTH, emojiPreset.name.codePointCount(0, emojiPreset.name.length))
        assertEquals("🙂".repeat(MAX_PRESET_NAME_LENGTH), emojiPreset.name)
    }

    @Test
    fun `a Custom Timer preset round-trips its set count`() {
        val original = custom(setCount = 5, workSeconds = 20, restSeconds = 10)
        val preset = original.toPreset(id = "custom", name = "", fallbackName = "fallback")
        val restored = custom().withPreset(preset)

        assertEquals(5, preset.setCount)
        assertEquals(original.setCount, restored.setCount)
        assertEquals(original.workMillis, restored.workMillis)
        assertEquals(original.restMillis, restored.restMillis)
        assertEquals(original.totalDurationMillis, restored.totalDurationMillis)
    }

    // Changing the workout

    @Test
    fun `steps grow with the duration and land on their multiples`() {
        // seconds, one step up, one step down
        val cases = listOf(
            Triple(45, 50, 40),
            Triple(43, 45, 40),
            Triple(115, 120, 110),
            Triple(120, 135, 115),
            Triple(300, 330, 285),
            Triple(330, 360, 300),
            Triple(5, 10, 5),
            Triple(3, 5, 3),
        )

        cases.forEach { (seconds, up, down) ->
            val state = tabata(workMinutes = seconds / 60, workSeconds = seconds % 60)
            assertEquals("$seconds up", up, state.stepped(SetupField.WORK, 1).secondsOf(SetupField.WORK))
            assertEquals("$seconds down", down, state.stepped(SetupField.WORK, -1).secondsOf(SetupField.WORK))
        }
    }

    @Test
    fun `only a Custom Timer steps down to no rest`() {
        assertEquals(0, custom(restSeconds = 5).stepped(SetupField.REST, -1).secondsOf(SetupField.REST))
        assertEquals(5, tabata(restSeconds = 5).stepped(SetupField.REST, -1).secondsOf(SetupField.REST))
        assertEquals(1, tabata().withSeconds(SetupField.REST, 0).secondsOf(SetupField.REST))
    }

    @Test
    fun `a duration stops at the longest the exact entry can show`() {
        val state = amrap(totalMinutes = 99, totalSeconds = 30).stepped(SetupField.WORK, 3)
        assertEquals(5_999, state.secondsOf(SetupField.WORK))
    }

    @Test
    fun `a new duration keeps the rounds and changes the total`() {
        val tabata = tabata(totalMinutes = 4, workSeconds = 20, restSeconds = 10)
            .withSeconds(SetupField.WORK, 40)
        assertEquals(8, tabata.roundCount)
        assertEquals(400_000L, tabata.totalDurationMillis)

        val emom = emom(totalMinutes = 20).withSeconds(SetupField.WORK, 90)
        assertEquals(20, emom.roundCount)
        assertEquals(1_800_000L, emom.totalDurationMillis)
    }

    @Test
    fun `rounds set the total of every mode that has them`() {
        assertEquals(300_000L, tabata(workSeconds = 20, restSeconds = 10).withRounds(10).totalDurationMillis)
        assertEquals(600_000L, emom().withRounds(10).totalDurationMillis)
        assertEquals(10, custom().withRounds(10).roundCount)
        assertEquals(1, emom().withRounds(0).roundCount)
        assertEquals(99, emom().withRounds(100).roundCount)
        assertEquals(amrap(), amrap().withRounds(3))
    }

    @Test
    fun `one more round never takes rounds from a longer stored workout`() {
        // 60 minutes every 30 seconds, from when the total was what one set.
        val stored = emom(totalMinutes = 60, intervalMinutes = 0, intervalSeconds = 30)
        assertEquals(120, stored.withRounds(121).roundCount)
        assertEquals(119, stored.withRounds(119).roundCount)
    }

    @Test
    fun `a stored partial last round stays until something changes`() {
        val stored = emom(totalMinutes = 1, totalSeconds = 5, intervalMinutes = 0, intervalSeconds = 20)
        assertEquals(65_000L, stored.runningMillis)
        assertEquals(4, stored.roundCount)
        assertEquals(100_000L, stored.withRounds(5).totalDurationMillis)
    }

    @Test
    fun `a new duration keeps more rounds than can be set`() {
        val stored = emom(totalMinutes = 60, intervalMinutes = 0, intervalSeconds = 30)
        assertEquals(120, stored.withSeconds(SetupField.WORK, 60).roundCount)
        assertEquals(120, stored.withSeconds(SetupField.WORK, 10).roundCount)
    }

    @Test
    fun `setting a value to what it is changes nothing`() {
        val partial = emom(totalMinutes = 1, totalSeconds = 5, intervalMinutes = 0, intervalSeconds = 20)
        assertEquals(partial, partial.withSeconds(SetupField.WORK, 20))
        assertEquals(partial, partial.withRounds(4))

        val single = emom(totalMinutes = 0, totalSeconds = 3, intervalMinutes = 0, intervalSeconds = 5)
        assertEquals("Fewer than one round", single, single.withRounds(0))
        assertEquals("Shorter than the least step", single, single.stepped(SetupField.WORK, -1))
    }

    @Test
    fun `the total of a Tabata counts its last phase whole`() {
        val state = tabata(totalMinutes = 1, totalSeconds = 30, workSeconds = 40, restSeconds = 20)
        assertEquals(100_000L, state.runningMillis)
    }
}
