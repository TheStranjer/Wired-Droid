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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.feature.admin.AdminSection
import zone.thewired.droid.navigation.entries.ADMIN_SECTION_DESTINATIONS
import zone.thewired.droid.navigation.entries.adminEntries
import zone.thewired.droid.navigation.entries.settingsEntry
import kotlin.test.Test
import kotlin.test.assertEquals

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

    /** The session the admin screens read: a server with one open report. */
    private val session =
        FakeAccountSession(TestDoubles.account("1").key).apply {
            admin.reports.reports = { _, _ ->
                Outcome.Success(Page(listOf(SampleData.adminReport("1")), null, null))
            }
            admin.reports.report = { Outcome.Success(SampleData.adminReport("1")) }
        }

    /** The handle of the account the sample report is about, as the list shows it. */
    private val targetHandle =
        SampleData
            .adminReport("1")
            .target
            .author
            .handle
            .toString()

    /**
     * Shows [backStack] through the settings' and the admin panel's entries, for an account with [held]
     * capabilities. The panel opens the sections of [destinations], or the app's own when it is null.
     */
    private fun showEntries(
        vararg backStack: NavKey,
        destinations: Map<AdminSection, (String) -> NavKey>? = probedSections,
    ) {
        val settingsFactory = settingsViewModelFactory()
        val factories = AdminTestDoubles.factories(session, compose.log)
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
                                if (destinations == null) {
                                    adminEntries(navigator, handle = HANDLE, factories = factories)
                                } else {
                                    // A test's own sections open no admin screen, so no factory is needed.
                                    adminEntries(navigator, handle = HANDLE, destinations = destinations)
                                }
                                entry<SectionProbe> { key -> Text("probe ${key.account}") }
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
