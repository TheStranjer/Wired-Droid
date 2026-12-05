package zone.thewired.droid.feature.autoscrobble

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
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
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.nowplaying.PlayerMode
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the auto-scrobble settings screen draws and reports. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class AutoScrobbleSettingsScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val reports = mutableListOf<String>()

    /** What the screen shows. */
    private var current by mutableStateOf(AutoScrobbleSettingsUiState())

    private val spotify = PlayerRow("com.spotify.music", "Spotify", PlayerMode.Always)
    private val newPipe = PlayerRow("org.schabi.newpipe", "NewPipe", PlayerMode.Ask)

    /** Auto-scrobble on, two apps and two accounts, the first on and taking Spotify. */
    private val filled =
        AutoScrobbleSettingsUiState(
            isEnabled = true,
            players = listOf(newPipe, spotify),
            accounts =
                listOf(
                    AccountRow(
                        key = "one",
                        handle = "@lain@wired.example",
                        isOn = true,
                        players = setOf(spotify.packageName),
                    ),
                    AccountRow(key = "two", handle = "@alice@example.social", isOn = false, players = emptySet()),
                ),
        )

    private fun show(
        state: AutoScrobbleSettingsUiState = AutoScrobbleSettingsUiState(),
        theme: ThemeName = ThemeName.Wired,
    ) {
        val actions =
            AutoScrobbleSettingsActions(
                onSetEnabled = { reports += "enabled $it" },
                onOpenAccess = { reports += "access" },
                onOpenAppInfo = { reports += "app info" },
                onRecheck = { reports += "recheck" },
                onOpenBatterySettings = { reports += "battery" },
                onOpenAutostart = { reports += "autostart" },
                onSetKeptListening = { reports += "kept $it" },
                onSetBypassed = { reports += "bypassed $it" },
                onSelectVisibility = { reports += "visibility $it" },
                onSetPlayerMode = { player, mode -> reports += "mode $player $mode" },
                onSetAccountOn = { account, isOn -> reports += "account $account $isOn" },
                onSetAccountPlayer = { account, player, isAllowed -> reports += "allow $account $player $isAllowed" },
                onSetAccountPlayerNamed = { account, player, isNamed -> reports += "name $account $player $isNamed" },
            )
        current = state
        compose.setContent {
            WiredTheme(theme) { AutoScrobbleSettingsScreen(state = current, actions = actions) }
        }
    }

    private fun capture(theme: ThemeName) {
        show(state = filled, theme = theme)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws the settings in the wired theme`() = capture(ThemeName.Wired)

    @Test
    fun `draws the settings in the lain theme`() = capture(ThemeName.Lain)

    @Test
    fun `draws the settings in the bnet theme`() = capture(ThemeName.Bnet)

    /** Shows the screen at [listener] and checks that the access section holds what that status calls for. */
    private fun assertAccessSection(listener: ListenerStatus?) {
        show(AutoScrobbleSettingsUiState(listener = listener))
        val texts =
            mapOf(
                ListenerStatus.Running to "notification access is on and the listener is running",
                ListenerStatus.Stopped to
                    "notification access is on, but the system has not started the listener, " +
                    "so nothing is recorded. re-check asks it to start; if this stays, " +
                    "switch access off and on again.",
                ListenerStatus.NotGranted to
                    "Wired Droid reads what your music apps play through notification access. " +
                    "it reads media sessions only, never your notifications.",
            )
        val restricted =
            listOf(
                "if the switch there is greyed out as a restricted setting, open app info, tap ⋮, " +
                    "choose allow restricted settings, then try again.",
                "[open app info]",
            )
        val isNotGranted = listener == ListenerStatus.NotGranted
        val shown =
            listOfNotNull(texts[listener], "[open notification access]", "[re-check now]") +
                if (isNotGranted) restricted else emptyList()
        val hidden = (texts - listener).values + if (isNotGranted) emptyList() else restricted

        shown.forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        hidden.forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun `shows a running listener`() = assertAccessSection(ListenerStatus.Running)

    @Test
    fun `shows a stopped listener`() = assertAccessSection(ListenerStatus.Stopped)

    @Test
    fun `shows the access steps without access`() = assertAccessSection(ListenerStatus.NotGranted)

    @Test
    fun `shows only the buttons before the first check`() = assertAccessSection(null)

    @Test
    fun `says whether battery optimization is off`() {
        val exempt = "battery optimization is off for Wired Droid."
        val optimized =
            "battery optimization is on for Wired Droid, so the system may stop it. " +
                "choose all apps in the list, find Wired Droid and pick don’t optimize."
        show()

        compose.onNodeWithText(optimized).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(exempt).assertDoesNotExist()
        compose.onNodeWithText("[battery optimization settings]").performScrollTo().performClick()

        current = AutoScrobbleSettingsUiState(isBatteryExempt = true)

        compose.onNodeWithText(exempt).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(optimized).assertDoesNotExist()
        compose.onNodeWithText("[battery optimization settings]").performScrollTo().performClick()
        assertEquals(listOf("battery", "battery"), reports)
    }

    @Test
    fun `shows the autostart steps only with an autostart page`() {
        val body =
            "on Xiaomi phones, also allow autostart for Wired Droid, " +
                "and in app info set battery saver to no restrictions."
        show()

        listOf(body, "[autostart settings]", "[open app info]").forEach {
            compose.onNodeWithText(it).assertDoesNotExist()
        }

        current = AutoScrobbleSettingsUiState(hasAutostartPage = true)

        compose.onNodeWithText(body).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("[autostart settings]").performScrollTo().performClick()
        compose.onNodeWithText("[open app info]").performScrollTo().performClick()
        assertEquals(listOf("autostart", "app info"), reports)
    }

    @Test
    fun `switches keep listening`() {
        val label = "keep listening in the background"
        show()

        compose
            .onNodeWithText("shows a lasting notification. Android is then much less likely to stop auto-scrobble.")
            .performScrollTo()
            .assertIsDisplayed()
        compose
            .onNodeWithText(label)
            .performScrollTo()
            .assertIsOff()
            .performClick()

        current = AutoScrobbleSettingsUiState(isKeptListening = true)

        compose.onNodeWithText(label).assertIsOn()
        assertEquals(listOf("kept true"), reports)
    }

    @Test
    fun `shows the stored choices`() {
        show(
            AutoScrobbleSettingsUiState(
                isEnabled = true,
                isPriorityBypassed = false,
                visibility = Visibility.FollowersOnly,
            ),
        )

        compose.onNodeWithText("auto-scrobble").assertIsOn()
        compose.onNodeWithText("ask me which one counts").assertIsOff()
        compose.onNodeWithText("followers only").assertIsSelected()
        compose.onNodeWithText("public").assertIsNotSelected()
        compose.onNodeWithText("mentioned people only").assertIsNotSelected()
    }

    @Test
    fun `cycles a player's mode`() {
        val antennaPod = PlayerRow("de.danoeh.antennapod", "AntennaPod", PlayerMode.Never)
        show(AutoScrobbleSettingsUiState(players = listOf(antennaPod, newPipe, spotify)))

        listOf("[always]", "[ask]", "[off]").forEach {
            compose.onNodeWithText(it).performScrollTo().performClick()
        }

        assertEquals(
            listOf(
                "mode com.spotify.music Ask",
                "mode org.schabi.newpipe Never",
                "mode de.danoeh.antennapod Always",
            ),
            reports,
        )
        compose.onNodeWithContentDescription("Spotify: always").assertExists()
    }

    @Test
    fun `turns an account on`() {
        show(filled)

        compose.onNodeWithText("@lain@wired.example").assertIsOn()
        compose
            .onNodeWithText("@alice@example.social")
            .assertIsOff()
            .performScrollTo()
            .performClick()

        assertEquals(listOf("account two true"), reports)
    }

    @Test
    fun `ticks a player for an account`() {
        val antennaPod = PlayerRow("de.danoeh.antennapod", "AntennaPod", PlayerMode.Never)
        show(filled.copy(players = listOf(antennaPod, newPipe, spotify)))

        compose.onNode(hasText("Spotify") and isToggleable()).assertIsOn()
        compose.onNode(hasText("AntennaPod") and isToggleable()).assertDoesNotExist()
        compose
            .onNode(hasText("NewPipe") and isToggleable())
            .assertIsOff()
            .performScrollTo()
            .performClick()

        assertEquals(listOf("allow one org.schabi.newpipe true"), reports)
    }

    @Test
    fun `offers to send the name of ticked apps only`() {
        show(filled)
        val label = "send “Spotify” as where it was played"

        compose.onNodeWithText("send “NewPipe” as where it was played").assertDoesNotExist()
        compose
            .onNodeWithText(label)
            .performScrollTo()
            .assertIsOff()
            .performClick()

        current =
            filled.copy(accounts = filled.accounts.map { it.copy(namedPlayers = setOf(spotify.packageName)) })

        // Only the first account is on, so the second offers nothing.
        compose.onNodeWithText(label).assertIsOn()
        assertEquals(listOf("name one com.spotify.music true"), reports)
    }

    @Test
    fun `explains sending app names while an account is on`() {
        val body =
            "listens can say which app played them. it is sent only for the apps you tick here, " +
                "and only to servers that keep it."
        show(filled.copy(accounts = filled.accounts.map { it.copy(isOn = false) }))

        compose.onNodeWithText(body).assertDoesNotExist()

        current = filled

        compose.onNodeWithText(body).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `shows the empty text without players`() {
        show()
        val empty = "apps show up here once they have played something"

        compose.onNodeWithText(empty).performScrollTo().assertIsDisplayed()

        current = filled

        compose.onNodeWithText(empty).assertDoesNotExist()
    }

    @Test
    fun `hides accounts while off`() {
        show(filled.copy(isEnabled = false))

        compose.onNodeWithText("> accounts").assertDoesNotExist()
        compose.onNodeWithText("@lain@wired.example").assertDoesNotExist()

        current = filled

        compose.onNodeWithText("> accounts").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `reports each control`() {
        show(AutoScrobbleSettingsUiState(listener = ListenerStatus.NotGranted))

        compose.onNodeWithText("public").assertIsSelected()
        listOf(
            "auto-scrobble",
            "[open notification access]",
            "[open app info]",
            "[re-check now]",
            "ask me which one counts",
            "unlisted",
        ).forEach { compose.onNodeWithText(it).performScrollTo().performClick() }

        assertEquals(
            listOf("enabled true", "access", "app info", "recheck", "bypassed true", "visibility Unlisted"),
            reports,
        )
    }
}
