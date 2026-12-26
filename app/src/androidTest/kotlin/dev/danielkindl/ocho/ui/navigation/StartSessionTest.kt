package dev.danielkindl.ocho.ui.navigation

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.danielkindl.ocho.domain.model.AmrapConfig
import dev.danielkindl.ocho.domain.model.SessionRequest
import org.junit.Rule
import org.junit.Test

/** One workout opens one session screen, however fast Start is tapped. */
class StartSessionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun doubleTapOnStart_opensOneSessionScreen() {
        lateinit var navController: NavHostController
        composeRule.setContent {
            navController = rememberNavController()
            NavHost(navController, startDestination = "setup") {
                composable("setup") {
                    Button(onClick = { navController.startSession(WORKOUT) }) { Text(START) }
                }
                composable(ROUTE_SESSION) { Text(SESSION) }
            }
        }

        composeRule.onNodeWithText(START).performTouchInput {
            down(center)
            up()
            advanceEventTime(DOUBLE_TAP_GAP_MILLIS)
            down(center)
            up()
        }
        composeRule.onNodeWithText(SESSION).assertIsDisplayed()
        composeRule.runOnUiThread { navController.popBackStack() }

        composeRule.onNodeWithText(START).assertIsDisplayed()
    }

    private companion object {
        const val START = "Start"
        const val SESSION = "Session screen"
        const val DOUBLE_TAP_GAP_MILLIS = 80L
        val WORKOUT = SessionRequest.Amrap(AmrapConfig(totalDurationMillis = 60_000L))
    }
}
