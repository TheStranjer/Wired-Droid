package zone.thewired.droid.feature.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.ListenAgeUnit
import zone.thewired.droid.core.designsystem.component.TextScaleFrame
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.push.PushStatus
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class SettingsScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val selectedThemes = mutableListOf<String>()
    private val avatarChoices = mutableListOf<Boolean>()
    private val mediaChoices = mutableListOf<Boolean>()
    private val pushChoices = mutableListOf<Boolean>()
    private val listenChoices = mutableListOf<Boolean>()
    private val listenAges = mutableListOf<Pair<Int, ListenAgeUnit>>()
    private val sourceChoices = mutableListOf<Boolean>()
    private val textScales = mutableListOf<Int>()
    private var saveCount = 0
    private var shareCount = 0
    private var autoScrobbleOpens = 0
    private var accountsOpens = 0
    private var backs = 0

    private fun show(
        settings: AppSettings = AppSettings(),
        theme: ThemeName = ThemeName.Wired,
        pushStatus: PushStatus = PushStatus.Off,
    ) {
        compose.setContent {
            WiredTheme(theme) {
                SettingsScreen(settings = settings, pushStatus = pushStatus, actions = actions())
            }
        }
    }

    private fun actions(
        onOpenFilters: (() -> Unit)? = null,
        onOpenConnected: (() -> Unit)? = null,
        onOpenAdmin: (() -> Unit)? = null,
    ): SettingsActions =
        SettingsActions(
            onSelectTheme = { selectedThemes += it },
            onSetAvatars = { avatarChoices += it },
            onSetMedia = { mediaChoices += it },
            onSetPush = { pushChoices += it },
            onSetListensShown = { listenChoices += it },
            onSetListenMaxAge = { amount, unit -> listenAges += amount to unit },
            onSetListenSourceShown = { sourceChoices += it },
            onSaveLogs = { saveCount++ },
            onShareLogs = { shareCount++ },
            onOpenAutoScrobble = { autoScrobbleOpens++ },
            onBack = { backs++ },
            onOpenFilters = onOpenFilters,
            onOpenConnected = onOpenConnected,
            onOpenAdmin = onOpenAdmin,
            onOpenAccounts = { accountsOpens++ },
            onSetTextScale = { textScales += it },
        )

    @Test
    fun `opens the accounts`() {
        show()
        compose.onNodeWithText("> accounts").assertIsDisplayed()
        compose.onNodeWithText("[manage accounts]").assertIsDisplayed().performClick()
        assertEquals(1, accountsOpens)
    }

    @Test
    fun `offers the content filters when an account is active`() {
        var opened = 0
        compose.setContent {
            WiredTheme {
                SettingsScreen(
                    settings = AppSettings(),
                    pushStatus = PushStatus.Off,
                    actions = actions(onOpenFilters = { opened++ }),
                )
            }
        }
        compose.onNodeWithContentDescription("content filters").performScrollTo().performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `hides the content filters without an active account`() {
        show()
        compose.onNodeWithContentDescription("content filters").assertDoesNotExist()
    }

    @Test
    fun `offers the connected timeline weights where the server has them`() {
        var opened = 0
        compose.setContent {
            WiredTheme {
                SettingsScreen(
                    settings = AppSettings(),
                    pushStatus = PushStatus.Off,
                    actions = actions(onOpenConnected = { opened++ }),
                )
            }
        }
        compose.onNodeWithContentDescription("connected timeline").performScrollTo().performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `hides the connected timeline weights elsewhere`() {
        show()
        compose.onNodeWithContentDescription("connected timeline").assertDoesNotExist()
    }

    /** Shows the settings to an account with [capability], with [onOpenAdmin] as the way to the admin panel. */
    private fun showAs(
        capability: Capability,
        onOpenAdmin: (() -> Unit)?,
    ) {
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides Capabilities(setOf(capability))) {
                    SettingsScreen(
                        settings = AppSettings(),
                        pushStatus = PushStatus.Off,
                        actions = actions(onOpenAdmin = onOpenAdmin),
                    )
                }
            }
        }
    }

    @Test
    fun `offers the admin panel to staff`() {
        var opened = 0
        showAs(Capability.AdminReports, onOpenAdmin = { opened++ })
        compose.onNodeWithText("[server admin]").performScrollTo().performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `hides the admin panel from an ordinary account`() {
        showAs(Capability.Polls, onOpenAdmin = {})
        compose.onNodeWithText("[server admin]").assertDoesNotExist()
    }

    @Test
    fun `hides the admin panel without an active account`() {
        showAs(Capability.AdminReports, onOpenAdmin = null)
        compose.onNodeWithText("[server admin]").assertDoesNotExist()
    }

    @Test
    fun `the back button leaves the settings`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, backs)
    }

    private fun capture(theme: ThemeName) {
        show(settings = AppSettings(themeId = theme.name.lowercase()), theme = theme)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws the settings in the wired theme`() = capture(ThemeName.Wired)

    @Test
    fun `draws the settings in the lain theme`() = capture(ThemeName.Lain)

    @Test
    fun `draws the settings in the bnet theme`() = capture(ThemeName.Bnet)

    @Test
    fun `shows every section`() {
        show()
        listOf("> theme", "> wired", "> lain", "> bnet", "> display", "show avatars", "show media previews").forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
        val explanation = "share the app’s recent log when reporting a problem; tokens and passwords are removed"
        val updates = listOf("> updates", "not checked yet")
        val lower = listOf("> notifications", "> listening", "[auto-scrobble]", "> diagnostics", explanation) + updates
        val buttons = listOf("[save logs to a file]", "[share logs]")
        (lower + buttons).forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun `opens auto-scrobble`() {
        show()
        compose.onNodeWithText("[auto-scrobble]").performScrollTo().performClick()
        assertEquals(1, autoScrobbleOpens)
    }

    @Test
    fun `starts with a settings heading`() {
        show()
        compose
            .onNodeWithText("> settings")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun `marks the stored theme as selected`() {
        show(AppSettings(themeId = "lain"))
        compose.onNodeWithText("> lain").assertIsSelected()
    }

    @Test
    fun `marks the default theme as selected for an unknown id`() {
        show(AppSettings(themeId = "no-such-theme"))
        compose.onNodeWithText("> wired").assertIsSelected()
    }

    @Test
    fun `reports the theme that was tapped`() {
        show()
        compose.onNodeWithText("> bnet").performClick()
        assertEquals(listOf("bnet"), selectedThemes)
    }

    @Test
    fun `shows the switches as stored`() {
        show(AppSettings(areAvatarsShown = false, isMediaShown = true))
        compose.onNodeWithText("show avatars").assertIsOff()
        compose.onNodeWithText("show media previews").assertIsOn()
    }

    @Test
    fun `reports the new state of the switches`() {
        show(AppSettings(areAvatarsShown = false, isMediaShown = true))
        compose.onNodeWithText("show avatars").performClick()
        compose.onNodeWithText("show media previews").performClick()
        assertEquals(listOf(true), avatarChoices)
        assertEquals(listOf(false), mediaChoices)
    }

    @Test
    fun `reports saving the logs`() {
        show()
        compose.onNodeWithText("[save logs to a file]").performScrollTo().performClick()
        assertEquals(1, saveCount)
    }

    @Test
    fun `reports sharing the logs`() {
        show()
        compose.onNodeWithText("[share logs]").performScrollTo().performClick()
        assertEquals(1, shareCount)
    }

    @Test
    fun `shows the push status for each status`() {
        var status by mutableStateOf<PushStatus>(PushStatus.Off)
        compose.setContent {
            WiredTheme { SettingsScreen(settings = AppSettings(), pushStatus = status, actions = actions()) }
        }
        val off = "push is off; it needs a UnifiedPush distributor app, such as ntfy"
        compose.onNodeWithText(off).performScrollTo().assertIsDisplayed()
        status = PushStatus.On
        compose.onNodeWithText("push is on for every account").performScrollTo().assertIsDisplayed()
        status = PushStatus.NoDistributor
        val advice = "install a UnifiedPush distributor app, such as ntfy, to get push notifications"
        compose.onNodeWithText(advice).performScrollTo().assertIsDisplayed()
        status = PushStatus.Failed("NETWORK")
        compose.onNodeWithText("push failed: NETWORK").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `reports the push switch`() {
        show()
        compose.onNodeWithText("push notifications").performScrollTo().performClick()
        assertEquals(listOf(true), pushChoices)
    }

    @Test
    fun `shows the listen switch as stored and reports it`() {
        show()
        compose
            .onNodeWithText("show listens on posts")
            .performScrollTo()
            .assertIsOn()
            .performClick()
        assertEquals(listOf(false), listenChoices)
    }

    @Test
    fun `shows the listen source switch as stored and reports it`() {
        show()
        compose
            .onNodeWithText("show which app a listen was played in")
            .performScrollTo()
            .assertIsOn()
            .performClick()
        assertEquals(listOf(false), sourceChoices)
    }

    @Test
    fun `keeps the listen source switch while listens are hidden`() {
        show(AppSettings(areListensShown = false, isListenSourceShown = false))
        compose.onNodeWithText("show which app a listen was played in").performScrollTo().assertIsOff()
    }

    @Test
    fun `hides the age while listens are hidden`() {
        show(AppSettings(areListensShown = false))
        compose.onNodeWithText("show listens on posts").performScrollTo().assertIsOff()
        compose.onNodeWithText("hide listens older than").assertDoesNotExist()
    }

    @Test
    fun `steps the listen age`() {
        show()
        compose.onNodeWithContentDescription("less").performScrollTo().performClick()
        compose.onNodeWithContentDescription("more").performScrollTo().performClick()
        assertEquals(listOf(1 to ListenAgeUnit.Days, 3 to ListenAgeUnit.Days), listenAges)
    }

    @Test
    fun `picks the listen age unit`() {
        show()
        compose.onNodeWithText("[hours]").performScrollTo().performClick()
        assertEquals(listOf(2 to ListenAgeUnit.Hours), listenAges)
        compose.onNodeWithText("[days]").assertIsSelected()
    }

    @Test
    fun `disables the steps at the ends`() {
        var amount by mutableIntStateOf(1)
        compose.setContent {
            WiredTheme {
                SettingsScreen(
                    settings = AppSettings(listenMaxAgeAmount = amount),
                    pushStatus = PushStatus.Off,
                    actions = actions(),
                )
            }
        }
        compose.onNodeWithContentDescription("less").assertIsNotEnabled()
        amount = 99
        compose.onNodeWithContentDescription("more").assertIsNotEnabled()
    }

    @Test
    fun `shows the text size as a percent`() {
        show(settings = AppSettings(textScalePercent = 130))
        compose.onNodeWithText("130%").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `steps the text size and resets it`() {
        show(settings = AppSettings(textScalePercent = 130))
        compose.onNodeWithContentDescription("smaller").performScrollTo().performClick()
        compose.onNodeWithContentDescription("larger").performScrollTo().performClick()
        compose.onNodeWithContentDescription("reset").performScrollTo().performClick()
        assertEquals(listOf(125, 135, 100), textScales)
    }

    @Test
    fun `disables the text size steps at the ends of the range`() {
        var percent by mutableIntStateOf(75)
        compose.setContent {
            WiredTheme {
                SettingsScreen(
                    settings = AppSettings(textScalePercent = percent),
                    pushStatus = PushStatus.Off,
                    actions = actions(),
                )
            }
        }
        compose.onNodeWithContentDescription("smaller").assertIsNotEnabled()
        percent = 200
        compose.onNodeWithContentDescription("larger").assertIsNotEnabled()
        percent = 100
        compose.onNodeWithContentDescription("reset").assertIsNotEnabled()
    }

    @Test
    fun `keeps every text size button in view at the largest size`() {
        compose.setContent {
            WiredTheme {
                TextScaleFrame(scale = 2f) {
                    SettingsScreen(
                        settings = AppSettings(textScalePercent = 200),
                        pushStatus = PushStatus.Off,
                        actions = actions(),
                    )
                }
            }
        }
        listOf("smaller", "larger", "reset").forEach {
            compose.onNodeWithContentDescription(it).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithContentDescription("reset").performClick()
        assertEquals(listOf(100), textScales)
    }

    @Test
    fun `shows a sample line and the pinch hint`() {
        show()
        // Each theme's swatch holds the same sentence; the text size section adds one more.
        compose
            .onAllNodesWithText("what people write stays readable")
            .assertCountEquals(ThemeName.entries.size + 1)
        compose.onNodeWithText("pinch with two fingers anywhere in the app to change it").assertExists()
    }
}
