package dev.danielkindl.ocho.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.view.WindowCompat
import dev.danielkindl.ocho.domain.model.Phase
import dev.danielkindl.ocho.ui.theme.OchoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** A session borrows the system bars; the screen after it needs them back. */
class PhaseScaffoldSystemBarsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun leavingASession_restoresTheStatusBarIcons() {
        var inSession by mutableStateOf(false)
        composeRule.setContent {
            OchoTheme(darkTheme = false) {
                if (inSession) PhaseScaffold(Phase.WORK) { Text("Session") } else Text("Setup")
            }
        }
        composeRule.runOnIdle { assertEquals("before the session", true, darkStatusIcons()) }

        inSession = true
        composeRule.runOnIdle { assertEquals("on the work plate", false, darkStatusIcons()) }

        inSession = false
        composeRule.runOnIdle { assertEquals("after the session", true, darkStatusIcons()) }
    }

    private fun darkStatusIcons(): Boolean {
        val window = composeRule.activity.window
        return WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars
    }
}
