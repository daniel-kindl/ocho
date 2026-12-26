package dev.danielkindl.ocho.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test

/** A surface role left unset falls back to Material's purple-tinted default. */
class ColorSchemeTest {

    @Test
    fun `light surfaces are Ocho neutrals`() = assertNoMaterialDefault(LightColors)

    @Test
    fun `dark surfaces are Ocho neutrals`() = assertNoMaterialDefault(DarkColors)

    private fun assertNoMaterialDefault(scheme: ColorScheme) {
        mapOf(
            "background" to scheme.background,
            "surface" to scheme.surface,
            "surfaceVariant" to scheme.surfaceVariant,
            "surfaceDim" to scheme.surfaceDim,
            "surfaceBright" to scheme.surfaceBright,
            "surfaceContainerLowest" to scheme.surfaceContainerLowest,
            "surfaceContainerLow" to scheme.surfaceContainerLow,
            "surfaceContainer" to scheme.surfaceContainer,
            "surfaceContainerHigh" to scheme.surfaceContainerHigh,
            "surfaceContainerHighest" to scheme.surfaceContainerHighest,
            "surfaceTint" to scheme.surfaceTint,
            "outline" to scheme.outline,
            "outlineVariant" to scheme.outlineVariant,
        ).forEach { (role, color) -> assertTrue("$role is not a green-tinted neutral: $color", color.isGreenTinted()) }
    }

    private fun Color.isGreenTinted(): Boolean = green >= red && green >= blue
}
