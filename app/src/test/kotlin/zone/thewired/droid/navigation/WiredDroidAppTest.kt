package zone.thewired.droid.navigation

import android.app.Application
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.AutoScrobbleTestDoubles.autoScrobbleOfferViewModelFactory
import zone.thewired.droid.ComposeTestDoubles.composeViewModelFactory
import zone.thewired.droid.FilterTestDoubles.filterEditorViewModelFactory
import zone.thewired.droid.FilterTestDoubles.filtersViewModelFactory
import zone.thewired.droid.ProfileTestDoubles.profileViewModelFactory
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.messagesViewModelFactory
import zone.thewired.droid.TestDoubles.notificationsViewModelFactory
import zone.thewired.droid.TestDoubles.scrobbleViewModelFactory
import zone.thewired.droid.TestDoubles.searchViewModelFactory
import zone.thewired.droid.TestDoubles.settingsViewModelFactory
import zone.thewired.droid.TestDoubles.shellState
import zone.thewired.droid.TestDoubles.signInViewModelFactory
import zone.thewired.droid.TestDoubles.timelineViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.shell.ShellUiState
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WiredDroidAppTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var timelineLoads = 0
    private val timelineFactory = timelineViewModelFactory(onLoad = { timelineLoads++ })
    private val messagesFactory = messagesViewModelFactory()
    private val searchFactory = searchViewModelFactory()
    private val notificationsFactory = notificationsViewModelFactory()
    private val profileFactory = profileViewModelFactory()
    private val scrobbleFactory = scrobbleViewModelFactory()
    private val signInFactory = signInViewModelFactory()
    private val offerFactory = autoScrobbleOfferViewModelFactory()
    private val settingsFactory = settingsViewModelFactory()
    private val filterSession = FakeAccountSession(account("1").key, Capabilities(setOf(Capability.FilterGroups)))
    private val filtersFactory = filtersViewModelFactory(filterSession, compose.log)
    private val filterEditorFactory = filterEditorViewModelFactory(filterSession, null, compose.log)
    private var backOwner: OnBackPressedDispatcherOwner? = null

    /** The state the app is shown with; a test changes it to recompose the app. */
    private val current = mutableStateOf(shellState(emptyList()))

    /** The bottom bar's tab with this label; any same-named screen content comes before it. */
    private fun tab(name: String) = compose.onAllNodesWithText(name).onLast()

    private fun show(
        state: ShellUiState = shellState(listOf(account("1"))),
        sharedLink: String? = null,
        onSharedLinkOpen: () -> Unit = {},
        onWritingChange: (Boolean) -> Unit = {},
        composeFactory: ViewModelProvider.Factory? = null,
    ) {
        current.value = state
        compose.setContent {
            backOwner = LocalOnBackPressedDispatcherOwner.current
            WiredTheme(current.value.themeName) {
                WiredDroidApp(
                    state = current.value,
                    onSwitchAccount = {},
                    onSignOut = {},
                    sharedLink = sharedLink,
                    onSharedLinkOpen = onSharedLinkOpen,
                    onWritingChange = onWritingChange,
                    composeViewModelFactory = composeFactory,
                    scrobbleViewModelFactory = scrobbleFactory,
                    autoScrobbleOfferViewModelFactory = offerFactory,
                    signInViewModelFactory = signInFactory,
                    timelineViewModelFactory = timelineFactory,
                    messagesViewModelFactory = messagesFactory,
                    searchViewModelFactory = searchFactory,
                    notificationsViewModelFactory = notificationsFactory,
                    profileViewModelFactory = profileFactory,
                    settingsViewModelFactory = settingsFactory,
                    filtersViewModelFactory = filtersFactory,
                    filterEditorViewModelFactory = filterEditorFactory,
                )
            }
        }
    }

    @Test
    fun `leaves sign in again once the account is signed in`() {
        show(shellState(listOf(account("1"))).copy(signedOut = account("1")))
        compose.onNodeWithContentDescription("sign in again").performClick()
        compose.onNodeWithText("> connect to your server").assertIsDisplayed()
        compose.runOnIdle { current.value = current.value.copy(signedOut = null) }
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        compose.onNodeWithText("> connect to your server").assertDoesNotExist()
    }

    @Test
    fun `starts on the active account's home with the home tab marked`() {
        show()
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        tab("home").assertIsSelected()
    }

    @Test
    fun `each tab opens its screen and is marked`() {
        show()
        mapOf(
            "notifs" to "Lain followed you",
            "search" to "accounts, #tags, posts…",
            "dms" to "Hello direct",
            "me" to "About me",
            "home" to "Hello timeline",
        ).forEach { (tab, title) ->
            tab(tab).performClick()
            compose.onNodeWithText(title).assertIsDisplayed()
            tab(tab).assertIsSelected()
        }
    }

    @Test
    fun `tapping home again on the timeline refreshes it`() {
        show()
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, timelineLoads) }
        tab("home").performClick()
        compose.waitUntil(timeoutMillis = LOAD_WAIT_MILLIS) { timelineLoads == 2 }
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
    }

    @Test
    fun `going back from a tab's first screen shows home`() {
        show()
        tab("search").performClick()
        compose.onNodeWithText("accounts, #tags, posts…").assertIsDisplayed()
        compose.runOnIdle { checkNotNull(backOwner).onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        tab("home").assertIsSelected()
    }

    @Test
    fun `the settings open the active account's content filters and their editor`() {
        show()
        compose.onNodeWithText("@user1@example.social").performClick()
        compose.onNodeWithText("settings").performClick()
        compose.onNodeWithContentDescription("content filters").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("spoilers"), timeoutMillis = LOAD_WAIT_MILLIS)
        // The top bar and the header of the filters both name the active account.
        compose.onAllNodesWithText("@user1@example.social").assertCountEquals(2)
        compose.onNodeWithContentDescription("add filter").performClick()
        compose.onNodeWithText("> new filter").assertIsDisplayed()
    }

    @Test
    fun `tells when the reader is writing`() {
        val writing = mutableListOf<Boolean>()
        show(onWritingChange = { writing += it }, composeFactory = composeViewModelFactory())
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(false), writing) }

        compose.onNodeWithContentDescription("post").performClick()
        compose.onNodeWithText("> new post").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(false, true), writing) }

        compose.runOnIdle { checkNotNull(backOwner).onBackPressedDispatcher.onBackPressed() }
        compose.waitUntil(timeoutMillis = LOAD_WAIT_MILLIS) { writing.size == 3 }
        compose.runOnIdle { assertEquals(listOf(false, true, false), writing) }
    }

    @Test
    fun `confirms a sent post`() {
        show(composeFactory = composeViewModelFactory())
        compose.onNodeWithContentDescription("post").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Hello world")
        compose.onNodeWithContentDescription("send").performClick()
        compose.waitUntilAtLeastOneExists(hasText("posted"), timeoutMillis = LOAD_WAIT_MILLIS)
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        compose.onNodeWithText("> new post").assertDoesNotExist()
    }

    @Test
    fun `opens a shared link in the scrobble form`() {
        var opened = 0
        show(sharedLink = "https://youtu.be/dQw4w9WgXcQ", onSharedLinkOpen = { opened++ })
        compose.onNodeWithText("> scrobble").assertIsDisplayed()
        assertEquals(1, opened)
    }

    @Test
    fun `opens a shared link once`() {
        var opened = 0
        show(sharedLink = "https://youtu.be/dQw4w9WgXcQ", onSharedLinkOpen = { opened++ })
        compose.onNodeWithText("> scrobble").assertIsDisplayed()
        // The link is still there: nothing cleared it before the app recomposes.
        compose.runOnIdle { current.value = current.value.copy(unreadNotifications = 1) }
        compose.onAllNodesWithText("> scrobble", substring = true).assertCountEquals(1)
        compose.onNodeWithText(account("1").handle.toString()).assertIsDisplayed()
        assertEquals(1, opened)
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        compose.onNodeWithText("> scrobble").assertDoesNotExist()
    }

    @Test
    fun `keeps a shared link until an account is signed in`() {
        var opened = 0
        show(
            state = shellState(emptyList()),
            sharedLink = "https://youtu.be/dQw4w9WgXcQ",
            onSharedLinkOpen = { opened++ },
        )
        compose.onNodeWithText("> connect to your server").assertIsDisplayed()
        assertEquals(0, opened)
    }
}

/** How long a test lets the timeline load before it gives up. */
private const val LOAD_WAIT_MILLIS = 10_000L
