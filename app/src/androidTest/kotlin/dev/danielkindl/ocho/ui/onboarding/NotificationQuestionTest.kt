package dev.danielkindl.ocho.ui.onboarding

import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.ContextCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import dev.danielkindl.ocho.MainActivity
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/** "Not now" is an answer: the next start of the app goes straight to the timers. */
@SdkSuppress(minSdkVersion = 33)
class NotificationQuestionTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun notNow_isRememberedAtTheNextStart() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assumeTrue(
            "Notifications are already allowed on this device",
            ContextCompat.checkSelfPermission(context, "android.permission.POST_NOTIFICATIONS") ==
                PackageManager.PERMISSION_DENIED,
        )

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForAny("Get started", "Not now", HOME)
            if (isShown("Get started")) composeRule.onNodeWithText("Get started").performClick()
            waitForAny("Not now", HOME)
            if (isShown("Not now")) composeRule.onNodeWithText("Not now").performClick()
            waitForAny(HOME)
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForAny("Not now", HOME)
            composeRule.onNodeWithText("Not now").assertDoesNotExist()
            composeRule.onNodeWithText(HOME).assertIsDisplayed()
        }
    }

    private fun waitForAny(vararg texts: String) =
        composeRule.waitUntil(timeoutMillis = 10_000L) { texts.any(::isShown) }

    private fun isShown(text: String): Boolean =
        composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private companion object {
        const val HOME = "Choose a timer"
    }
}
