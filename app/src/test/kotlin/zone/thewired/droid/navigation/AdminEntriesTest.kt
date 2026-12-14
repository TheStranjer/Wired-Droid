package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.serialization.Serializable
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.TestDoubles
import zone.thewired.droid.TestDoubles.settingsViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.signin.AdminAccess
import zone.thewired.droid.core.protocol.signin.SignInStart
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.feature.admin.AdminSection
import zone.thewired.droid.navigation.entries.ADMIN_SECTION_DESTINATIONS
import zone.thewired.droid.navigation.entries.adminEntries
import zone.thewired.droid.navigation.entries.settingsEntry
import zone.thewired.droid.signin.BrowserLauncher
import zone.thewired.droid.signin.SignInTestDoubles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Checks how the app moves into, through and out of the admin panel. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdminEntriesTest {
    /** Hosts the destinations. */
    @get:Rule
    val compose = WiredComposeRule()

    /** A reports section that opens a [SectionProbe]. */
    private val probedSections: Map<AdminSection, (String) -> NavKey> =
        mapOf(AdminSection.Reports to { account -> SectionProbe(account) })

    /** The capabilities of the account the screens are shown for; a test may change them while they show. */
    private var held by mutableStateOf(setOf(Capability.AdminReports))

    /** The session the admin screens read: a server with one open report and one account. */
    private val session =
        FakeAccountSession(TestDoubles.account("1").key).apply {
            admin.reports.reports = { _, _ ->
                Outcome.Success(Page(listOf(SampleData.adminReport("1")), null, null))
            }
            admin.reports.report = { Outcome.Success(SampleData.adminReport("1")) }
            admin.users.users = { _, _ ->
                Outcome.Success(Page(listOf(SampleData.adminUser("2")), null, null))
            }
            admin.users.user = { Outcome.Success(SampleData.adminUserDetail("2")) }
            admin.config.config = {
                Outcome.Success(AdminConfigSnapshot(settings = emptyMap(), isRebootNeeded = false))
            }
        }

    /** The handle of the sample account, as the users list shows it. */
    private val userHandle =
        SampleData
            .adminUser("2")
            .author
            .handle
            .toString()

    /** The handle of the account the sample report is about, as the list shows it. */
    private val targetHandle =
        SampleData
            .adminReport("1")
            .target
            .author
            .handle
            .toString()

    /** The addresses the browser was asked to open. */
    private val browsed = mutableListOf<String>()

    /** Records what the panel asks the browser to open. */
    private val browserLauncher = BrowserLauncher { _, url -> browsed += url }

    /**
     * Shows [backStack] through the settings' and the admin panel's entries, for an account with [held]
     * capabilities. The panel opens the sections of [destinations], or the app's own when it is null, and its
     * home's view model comes from [home].
     */
    private fun showEntries(
        vararg backStack: NavKey,
        destinations: Map<AdminSection, (String) -> NavKey>? = probedSections,
        home: ViewModelProvider.Factory = AdminTestDoubles.home(compose.log),
    ) {
        val settingsFactory = settingsViewModelFactory()
        val factories = AdminTestDoubles.factories(session, compose.log).copy(home = home)
        compose.setContent {
            val stack = remember { mutableStateListOf(*backStack) }
            val navigator = remember { Navigator(stack) }
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides Capabilities(held)) {
                    NavDisplay(
                        backStack = stack,
                        onBack = navigator::back,
                        entryProvider =
                            entryProvider<NavKey> {
                                settingsEntry(navigator, settingsFactory, activeAccount = "key")
                                adminEntries(
                                    navigator = navigator,
                                    handle = HANDLE,
                                    browserLauncher = browserLauncher,
                                    factories = factories,
                                    destinations = destinations ?: ADMIN_SECTION_DESTINATIONS,
                                )
                                entry<SectionProbe> { key -> Text("probe ${key.account}") }
                                // Stands in for the profile, which has its own tests.
                                entry<Profile> { key -> Text("profile ${key.accountId}") }
                            },
                    )
                }
            }
        }
    }

    /** Waits for a node that reads [text], which the view models' work brings on screen. */
    private fun awaitText(text: String) {
        compose.waitUntilAtLeastOneExists(hasText(text), timeoutMillis = WAIT_MILLIS)
    }

    /** The home's admin sign-in goes to the app's browser launcher. */
    @Test
    fun `the admin home opens the admin sign-in in the browser`() {
        val flow =
            SignInTestDoubles.RecordingFlow(
                started =
                    Outcome.Success(SignInStart("https://example.social/authorize", SignInTestDoubles.state)),
            )
        val account = TestDoubles.account("1").copy(adminAccess = AdminAccess.NotGranted)
        val home = AdminTestDoubles.home(log = compose.log, accounts = listOf(account), flow = flow)
        showEntries(AdminHome(account = "key"), home = home)

        compose.onNodeWithText("[grant admin access]").performClick()

        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { browsed.isNotEmpty() }
        assertEquals(listOf("https://example.social/authorize"), browsed)
    }

    /** The section's destination is built for the account the home is for. */
    @Test
    fun `the admin home opens a section for its account`() {
        showEntries(AdminHome(account = "key"))
        compose.onNodeWithText("reports", substring = true).performClick()
        compose.onNodeWithText("probe key").assertIsDisplayed()
    }

    /** The account may use the users section, but there is no destination for it. */
    @Test
    fun `the admin home hides sections the app cannot open yet`() {
        held = setOf(Capability.AdminReports, Capability.AdminUsers)
        showEntries(AdminHome(account = "key"))
        compose.onNodeWithText("[reports]").assertIsDisplayed()
        compose.onNodeWithText("[users]").assertDoesNotExist()
    }

    /** Back leaves the panel for the settings it was opened from. */
    @Test
    fun `the admin home goes back`() {
        showEntries(Settings, AdminHome(account = "key"))
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("> settings").assertIsDisplayed()
    }

    /** With the app's own destinations, the panel opens with the reports section. */
    @Test
    fun `settings opens the admin home for staff`() {
        showEntries(Settings, destinations = null)
        compose.onNodeWithText("[server admin]").performScrollTo().performClick()
        compose.onNodeWithText("> server admin").assertIsDisplayed()
        compose.onNodeWithText("[reports]").assertIsDisplayed()
    }

    /** The reports section shows only to an account that may handle reports. */
    @Test
    fun `the admin home lists the reports section`() {
        showEntries(AdminHome(account = session.account.storageKey), destinations = null)
        compose.onNodeWithText("[reports]").assertIsDisplayed()
        compose.runOnIdle { held = setOf(Capability.AdminUsers) }
        compose.onNodeWithText("[reports]").assertDoesNotExist()
    }

    /** The app's own reports section is built for the account it is opened for. */
    @Test
    fun `the app's reports section is the account's reports`() {
        val open = ADMIN_SECTION_DESTINATIONS.getValue(AdminSection.Reports)
        assertEquals(AdminReports(account = "key"), open("key"))
    }

    /** The app's own reports section leads to the server's reports. */
    @Test
    fun `the reports section opens the reports list`() {
        showEntries(AdminHome(account = session.account.storageKey), destinations = null)
        compose.onNodeWithText("[reports]").performClick()
        awaitText(targetHandle)
    }

    /** A tap on a report's row opens that report, and back returns to the list. */
    @Test
    fun `a report opens from the list and goes back`() {
        showEntries(AdminReports(account = session.account.storageKey), destinations = null)
        awaitText(targetHandle)
        compose.onNodeWithText(targetHandle).performClick()
        awaitText("> handle it")
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("> handle it").assertDoesNotExist()
        compose.onNodeWithText("[closed]").assertIsDisplayed()
        awaitText(targetHandle)
    }

    /** The app's own users section leads to the server's accounts. */
    @Test
    fun `the users section opens the users list`() {
        held = setOf(Capability.AdminUsers)
        showEntries(AdminHome(account = session.account.storageKey), destinations = null)
        compose.onNodeWithText("[users]").performClick()
        awaitText(userHandle)
    }

    /** A tap on an account's row opens its admin page, and back returns to the list. */
    @Test
    fun `an account opens from the users list and goes back`() {
        showEntries(AdminUsers(account = session.account.storageKey), destinations = null)
        awaitText(userHandle)
        compose.onNodeWithText(userHandle).performClick()
        awaitText("> actions")
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("> actions").assertDoesNotExist()
        awaitText(userHandle)
    }

    /** A tap on the reported account opens that account's admin page. */
    @Test
    fun `a report's reported account opens its admin page`() {
        session.admin.users.user = { Outcome.Success(SampleData.adminUserDetail("9")) }
        showEntries(AdminReportPage(account = session.account.storageKey, reportId = "1"), destinations = null)
        awaitText("> handle it")
        // The reported posts name their author too; the reported account's row comes first.
        compose.onAllNodesWithText(targetHandle).onFirst().performClick()
        awaitText("admin name: user9")
    }

    /** A tap on an account page's account row opens its public profile. */
    @Test
    fun `an account page opens the public profile`() {
        showEntries(AdminUserPage(account = session.account.storageKey, userId = "2"), destinations = null)
        awaitText(userHandle)
        compose.onNodeWithText(userHandle).performClick()
        compose.onNodeWithText("profile 2").assertIsDisplayed()
    }

    /** The app's own config section leads to the server's config. */
    @Test
    fun `the config section opens the config screen`() {
        held = setOf(Capability.AdminConfig)
        showEntries(AdminHome(account = session.account.storageKey), destinations = null)
        compose.onNodeWithText("[instance config]").performClick()
        awaitText("nothing to configure here.")
        assertTrue(
            session.admin.config.calls
                .first()
                .startsWith("config"),
        )
    }

    /** Back leaves the config screen for the admin home. */
    @Test
    fun `the config screen goes back to the admin home`() {
        held = setOf(Capability.AdminConfig)
        showEntries(AdminHome(account = session.account.storageKey), destinations = null)
        compose.onNodeWithText("[instance config]").performClick()
        awaitText("nothing to configure here.")
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("> sections").assertIsDisplayed()
    }

    /** The config section shows only to an account that may manage the config. */
    @Test
    fun `the config section is hidden without the capability`() {
        showEntries(AdminHome(account = session.account.storageKey), destinations = null)
        compose.onNodeWithText("[reports]").assertIsDisplayed()
        compose.onNodeWithText("[instance config]").assertDoesNotExist()
    }

    /** A stand-in for a section's destination, which shows the account it was opened for. */
    @Serializable
    private data class SectionProbe(
        /** The `storageKey` the section was opened for. */
        val account: String,
    ) : NavKey
}

/** The handle the admin panel's header shows. */
private const val HANDLE = "@lain@wired.example"

/** How long a test lets the view models and the pager do their work before it gives up. */
private const val WAIT_MILLIS = 10_000L
