package zone.thewired.droid.feature.admin

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.signin.AdminAccess
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L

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

    /** The accounts the route reads; the active one holds the admin scopes unless a test changes it. */
    private val accounts =
        AdminAccessTestDoubles.FakeAccounts(AdminAccessTestDoubles.account(AdminAccess.Granted))

    /** The sign-in flow the admin sign-in goes through. */
    private val flow = AdminAccessTestDoubles.ScriptedFlow()

    /** The addresses the route asked to open in the browser. */
    private val browsed = mutableListOf<String>()

    /** Shows the route for an account with [capabilities], with the sections of [available] built. */
    private fun showRoute(
        capabilities: Capabilities,
        available: Set<AdminSection>,
    ) {
        val factory =
            viewModelFactory {
                initializer {
                    AdminAccessTestDoubles.viewModel(accounts = accounts, flow = flow, log = compose.log)
                }
            }
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides capabilities) {
                    AdminHomeRoute(
                        account = "@lain@wired.example",
                        available = AdminSections(available.toList()),
                        onOpen = { opened += it },
                        onBack = { backCount++ },
                        onOpenBrowser = { browsed += it },
                        viewModelFactory = factory,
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

    /** The offer's button starts the admin sign-in, whose address goes to the caller. */
    @Test
    fun `an account without admin access is offered the admin sign-in`() {
        accounts.active.value = AdminAccessTestDoubles.account(AdminAccess.NotGranted)
        showRoute(capabilities = Capabilities(setOf(Capability.AdminReports)), available = AdminSection.entries.toSet())
        compose.onNodeWithText("[reports]").assertDoesNotExist()

        compose.onNodeWithText("[grant admin access]").performClick()

        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { browsed.isNotEmpty() }
        assertEquals(listOf(AdminAccessTestDoubles.AUTHORIZE_URL), browsed)
    }

    /** Once the account's token is granted the scopes, the sections come back. */
    @Test
    fun `the sections appear once admin access is granted`() {
        accounts.active.value = AdminAccessTestDoubles.account(AdminAccess.NotGranted)
        showRoute(capabilities = Capabilities(setOf(Capability.AdminReports)), available = AdminSection.entries.toSet())

        compose.runOnIdle { accounts.active.value = AdminAccessTestDoubles.account(AdminAccess.Granted) }

        compose.onNodeWithText("[reports]").assertIsDisplayed()
        compose.onNodeWithText("[grant admin access]").assertDoesNotExist()
    }

    /** A start the server refuses is said on the screen. */
    @Test
    fun `a failed admin sign-in is said`() {
        accounts.active.value = AdminAccessTestDoubles.account(AdminAccess.NotGranted)
        flow.started = Outcome.Failure(SessionError.Unauthorized)
        showRoute(capabilities = Capabilities.NONE, available = emptySet())

        compose.onNodeWithText("[grant admin access]").performClick()

        compose.onNodeWithText("could not start the admin sign-in. try again.").assertIsDisplayed()
        assertEquals(emptyList(), browsed)
    }

    /** The header's back button leaves the panel. */
    @Test
    fun `back leaves`() {
        showRoute(capabilities = Capabilities.NONE, available = emptySet())

        compose.onNodeWithContentDescription("back").performClick()

        assertEquals(1, backCount)
    }
}
