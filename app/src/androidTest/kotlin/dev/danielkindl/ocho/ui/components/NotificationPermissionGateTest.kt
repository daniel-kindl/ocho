package dev.danielkindl.ocho.ui.components

import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.filters.SdkSuppress
import dev.danielkindl.ocho.ui.theme.OchoTheme
import org.junit.Rule
import org.junit.Test

/** The notification question comes once for each start of the app, not after each rotation. */
@SdkSuppress(minSdkVersion = 33)
class NotificationPermissionGateTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun notNow_staysDismissedAfterTheActivityIsRecreated() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            CompositionLocalProvider(
                LocalContext provides NotificationsDeniedContext(LocalContext.current),
            ) {
                OchoTheme {
                    NotificationPermissionGate { Text(APP_CONTENT) }
                }
            }
        }
        composeRule.onNodeWithText("Not now").performClick()
        composeRule.onNodeWithText(APP_CONTENT).assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText(APP_CONTENT).assertIsDisplayed()
    }

    /** Reports every permission as denied, whatever the test device granted. */
    private class NotificationsDeniedContext(base: Context) : ContextWrapper(base) {
        override fun checkPermission(permission: String, pid: Int, uid: Int): Int =
            PackageManager.PERMISSION_DENIED
    }

    private companion object {
        const val APP_CONTENT = "App content"
    }
}
