package dev.danielkindl.ocho.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import dev.danielkindl.ocho.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test

/** The bundled fonts are variable: without an axis setting each one draws its default weight. */
class FontWeightTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theClockFontIsDrawnBold() {
        val bold = FontFamily(
            Font(
                R.font.space_grotesk,
                FontWeight.Bold,
                variationSettings = FontVariation.Settings(FontVariation.weight(700)),
            ),
        )
        var expected = 0
        var actual = 0
        composeRule.setContent {
            expected = widthOf(bold, FontWeight.Bold)
            actual = widthOf(SpaceGroteskFamily, FontWeight.Bold)
        }

        composeRule.runOnIdle { assertEquals(expected, actual) }
    }

    @Test
    fun theTextFontHasDistinctWeights() {
        var normal = 0
        var semiBold = 0
        composeRule.setContent {
            normal = widthOf(IbmPlexSansFamily, FontWeight.Normal)
            semiBold = widthOf(IbmPlexSansFamily, FontWeight.SemiBold)
        }

        composeRule.runOnIdle { assertNotEquals(normal, semiBold) }
    }

    @Composable
    private fun widthOf(family: FontFamily, weight: FontWeight): Int =
        rememberTextMeasurer().measure(
            "Every minute 0123456789",
            TextStyle(fontFamily = family, fontWeight = weight, fontSize = 76.sp),
            softWrap = false,
        ).size.width
}
