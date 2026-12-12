package zone.thewired.droid.feature.admin

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Checks which sections the admin home shows and what its buttons do. */
@RunWith(AndroidJUnit4::class)
class AdminHomeRouteTest {
    /** Hosts the route. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The sections the route asked to open, oldest first. */
    private val opened = mutableListOf<AdminSection>()

    /** How many times the route asked to leave. */
    private var backCount = 0

    /** Shows the route for an account with [capabilities], with the sections of [available] built. */
    private fun showRoute(
        capabilities: Capabilities,
        available: Set<AdminSection>,
    ) {
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides capabilities) {
                    AdminHomeRoute(
                        account = "@lain@wired.example",
                        available = AdminSections(available.toList()),
                        onOpen = { opened += it },
                        onBack = { backCount++ },
                    )
                }
            }
        }
    }

    /** Stats lacks the capability and the config section is not built, so neither shows. */
    @Test
    fun `shows the available sections the account may use, in order`() {
        showRoute(
            capabilities =
                Capabilities(setOf(Capability.AdminReports, Capability.AdminUsers, Capability.AdminConfig)),
            available = setOf(AdminSection.Users, AdminSection.Reports, AdminSection.Stats),
        )

        val reports = compose.onNodeWithText("reports", substring = true).assertIsDisplayed()
        val users = compose.onNodeWithText("users", substring = true).assertIsDisplayed()
        assertTrue(reports.fetchSemanticsNode().positionInRoot.y < users.fetchSemanticsNode().positionInRoot.y)
        compose.onNodeWithText("instance config", substring = true).assertDoesNotExist()
        compose.onNodeWithText("stats", substring = true).assertDoesNotExist()
    }

    /** The button hands its own section to the caller. */
    @Test
    fun `tapping a section opens it`() {
        showRoute(
            capabilities = Capabilities(setOf(Capability.AdminReports, Capability.AdminUsers)),
            available = AdminSection.entries.toSet(),
        )

        compose.onNodeWithText("users", substring = true).performClick()

        assertEquals(listOf(AdminSection.Users), opened)
    }

    /** An ordinary account gets the empty message and no heading over nothing. */
    @Test
    fun `an account with no admin capability sees that there is nothing to administer`() {
        showRoute(capabilities = Capabilities.NONE, available = AdminSection.entries.toSet())

        compose.onNodeWithText("nothing to administer here.").assertIsDisplayed()
        compose.onNodeWithText("> sections").assertDoesNotExist()
    }

    /** The header's back button leaves the panel. */
    @Test
    fun `back leaves`() {
        showRoute(capabilities = Capabilities.NONE, available = emptySet())

        compose.onNodeWithContentDescription("back").performClick()

        assertEquals(1, backCount)
    }
}
