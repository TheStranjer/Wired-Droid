package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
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
import zone.thewired.droid.TestDoubles.settingsViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.feature.admin.AdminSection
import zone.thewired.droid.navigation.entries.adminEntries
import zone.thewired.droid.navigation.entries.settingsEntry
import kotlin.test.Test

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

    /**
     * Shows [backStack] through the settings' and the admin panel's entries, for an account with [capabilities].
     * The panel opens the sections of [destinations], or the app's own when it is null.
     */
    private fun showEntries(
        vararg backStack: NavKey,
        capabilities: Set<Capability> = setOf(Capability.AdminReports),
        destinations: Map<AdminSection, (String) -> NavKey>? = probedSections,
    ) {
        val settingsFactory = settingsViewModelFactory()
        compose.setContent {
            val stack = remember { mutableStateListOf(*backStack) }
            val navigator = remember { Navigator(stack) }
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides Capabilities(capabilities)) {
                    NavDisplay(
                        backStack = stack,
                        onBack = navigator::back,
                        entryProvider =
                            entryProvider<NavKey> {
                                settingsEntry(navigator, settingsFactory, activeAccount = "key")
                                if (destinations == null) {
                                    adminEntries(navigator, handle = HANDLE)
                                } else {
                                    adminEntries(navigator, handle = HANDLE, destinations = destinations)
                                }
                                entry<SectionProbe> { key -> Text("probe ${key.account}") }
                            },
                    )
                }
            }
        }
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
        showEntries(AdminHome(account = "key"), capabilities = setOf(Capability.AdminReports, Capability.AdminUsers))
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

    /** With the app's own destinations, which are still none, the panel opens with no section. */
    @Test
    fun `settings opens the admin home for staff`() {
        showEntries(Settings, destinations = null)
        compose.onNodeWithText("[server admin]").performScrollTo().performClick()
        compose.onNodeWithText("> server admin").assertIsDisplayed()
        compose.onNodeWithText("[reports]").assertDoesNotExist()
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
