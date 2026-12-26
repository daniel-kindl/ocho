package dev.danielkindl.ocho.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import dev.danielkindl.ocho.domain.model.Phase
import org.junit.Assert.assertTrue
import org.junit.Test

/** The design system's contract: text on a phase plate has at least 4.5:1 contrast. */
class PhaseThemeContrastTest {

    @Test
    fun `text is readable on every plate`() = forEveryTheme { name, theme ->
        assertReadable(name, theme.onPlate, theme.plate)
    }

    @Test
    fun `the primary control label is readable on its fill`() = forEveryTheme { name, theme ->
        assertReadable("$name control", theme.onPlate, theme.controlFill.compositeOver(theme.plate))
    }

    @Test
    fun `work and rest differ in lightness as well as hue`() {
        listOf(false, true).forEach { dark ->
            val ratio = contrast(phaseTheme(Phase.WORK, dark).plate, phaseTheme(Phase.REST, dark).plate)
            assertTrue("dark=$dark: work and rest plates are only $ratio:1 apart", ratio >= 2f)
        }
    }

    private fun forEveryTheme(check: (String, PhaseTheme) -> Unit) {
        Phase.entries.forEach { phase ->
            listOf(false, true).forEach { dark -> check("$phase dark=$dark", phaseTheme(phase, dark)) }
        }
    }

    private fun assertReadable(name: String, text: Color, background: Color) {
        val ratio = contrast(text, background)
        assertTrue("$name is only $ratio:1", ratio >= 4.5f)
    }

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }
}
