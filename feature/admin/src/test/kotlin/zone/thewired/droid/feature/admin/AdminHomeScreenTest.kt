package zone.thewired.droid.feature.admin

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks the admin home's offer of the admin sign-in. */
@RunWith(AndroidJUnit4::class)
class AdminHomeScreenTest {
    /** Hosts the screen. */
    @get:Rule
    val compose = WiredComposeRule()

    /** How many times the screen asked for the admin sign-in. */
    private var grantCount = 0

    /** Shows the screen with every section, offering the admin sign-in. */
    private fun showPrompt(
        isStarting: Boolean = false,
        hasError: Boolean = false,
    ) {
        compose.setContent {
            WiredTheme {
                AdminHomeScreen(
                    sections = AdminSections(AdminSection.entries),
                    account = "@lain@wired.example",
                    onOpen = {},
                    onBack = {},
                    isGrantNeeded = true,
                    isStarting = isStarting,
                    hasError = hasError,
                    onGrant = { grantCount++ },
                )
            }
        }
    }

    /** The sections would all be refused, so the offer takes their place. */
    @Test
    fun `the offer replaces the sections`() {
        showPrompt()

        compose.onNodeWithText("> admin access").assertIsDisplayed()
        compose.onNodeWithText("without admin access", substring = true).assertIsDisplayed()
        compose.onNodeWithText("> sections").assertDoesNotExist()
        compose.onNodeWithText("[reports]").assertDoesNotExist()
        compose.onNodeWithText("if a section says", substring = true).assertIsDisplayed()
        compose.onNodeWithText("could not start", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the button asks for the admin sign-in`() {
        showPrompt()

        compose.onNodeWithText("[grant admin access]").assertIsEnabled().performClick()

        assertEquals(1, grantCount)
    }

    @Test
    fun `the button is disabled while the sign-in starts`() {
        showPrompt(isStarting = true)

        compose.onNodeWithText("[grant admin access]").assertIsNotEnabled()
    }

    @Test
    fun `a failed start is said`() {
        showPrompt(hasError = true)

        compose.onNodeWithText("could not start the admin sign-in. try again.").assertIsDisplayed()
    }
}
