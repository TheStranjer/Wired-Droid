package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.AutoScrobbleTestDoubles.autoScrobbleOfferViewModelFactory
import zone.thewired.droid.AutoScrobbleTestDoubles.autoScrobbleSettingsViewModelFactory
import zone.thewired.droid.ComposeTestDoubles.composeViewModelFactory
import zone.thewired.droid.ListenTestDoubles.listenHistoryViewModelFactory
import zone.thewired.droid.ProfileTestDoubles.profileViewModelFactory
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.chatViewModelFactory
import zone.thewired.droid.TestDoubles.engagementViewModelFactory
import zone.thewired.droid.TestDoubles.mediaViewModelFactory
import zone.thewired.droid.TestDoubles.messagesViewModelFactory
import zone.thewired.droid.TestDoubles.notificationsViewModelFactory
import zone.thewired.droid.TestDoubles.scrobbleViewModelFactory
import zone.thewired.droid.TestDoubles.searchViewModelFactory
import zone.thewired.droid.TestDoubles.settingsViewModelFactory
import zone.thewired.droid.TestDoubles.shellState
import zone.thewired.droid.TestDoubles.signInViewModelFactory
import zone.thewired.droid.TestDoubles.threadViewModelFactory
import zone.thewired.droid.TestDoubles.timelineViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.signin.BeginResult
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.navigation.entries.autoScrobbleSettingsEntry
import zone.thewired.droid.navigation.entries.bookmarksEntry
import zone.thewired.droid.navigation.entries.chatEntry
import zone.thewired.droid.navigation.entries.composeEntry
import zone.thewired.droid.navigation.entries.directMessagesEntry
import zone.thewired.droid.navigation.entries.editProfileEntry
import zone.thewired.droid.navigation.entries.engagementEntry
import zone.thewired.droid.navigation.entries.hashtagEntry
import zone.thewired.droid.navigation.entries.homeEntry
import zone.thewired.droid.navigation.entries.listenHistoryEntry
import zone.thewired.droid.navigation.entries.mediaEntry
import zone.thewired.droid.navigation.entries.notificationsEntry
import zone.thewired.droid.navigation.entries.profileEntry
import zone.thewired.droid.navigation.entries.scrobbleEntry
import zone.thewired.droid.navigation.entries.searchEntry
import zone.thewired.droid.navigation.entries.settingsEntry
import zone.thewired.droid.navigation.entries.signInEntry
import zone.thewired.droid.navigation.entries.threadEntry
import zone.thewired.droid.signin.BrowserLauncher
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, qualifiers = "w360dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EntriesTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val opened = mutableListOf<String>()
    private val published = mutableListOf<Pair<String, Post>>()
    private val notices = mutableListOf<String>()

    /** Shows [key] through every destination's entry; signing in answers [signInResult]. */
    private fun showEntry(
        key: NavKey,
        signInResult: BeginResult = BeginResult.Unsupported(reasons = emptyList()),
        timelineKind: TimelineKind = TimelineKind.Home,
        hasChats: Boolean = false,
        root: NavKey? = null,
        sendResult: Outcome<Post> = Outcome.Success(SampleData.post()),
        profileAccountId: String = "1",
        quoteId: String? = null,
        offerOptIn: AutoScrobbleOptIn = AutoScrobbleOptIn.On,
    ) {
        val composeFactory = composeViewModelFactory(sendResult, quoteId)
        val settingsFactory = settingsViewModelFactory()
        val autoScrobbleFactory = autoScrobbleSettingsViewModelFactory()
        val signInFactory = signInViewModelFactory(signInResult)
        val timelineFactory = timelineViewModelFactory(timelineKind)
        val messagesFactory = messagesViewModelFactory(hasChats)
        val chatFactory = chatViewModelFactory()
        val mediaFactory = mediaViewModelFactory()
        val threadFactory = threadViewModelFactory()
        val engagementFactory = engagementViewModelFactory()
        val searchFactory = searchViewModelFactory()
        val notificationsFactory = notificationsViewModelFactory()
        val profileFactory = profileViewModelFactory(profileAccountId)
        val scrobbleFactory = scrobbleViewModelFactory()
        val offerFactory = autoScrobbleOfferViewModelFactory(offerOptIn)
        val listenHistoryFactory = listenHistoryViewModelFactory()
        val launcher = BrowserLauncher { _, url -> opened += url }
        compose.setContent {
            val backStack = remember { mutableStateListOf(*listOfNotNull(root, key).toTypedArray()) }
            val navigator = remember { Navigator(backStack) }
            WiredTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = navigator::back,
                    entryProvider =
                        entryProvider<NavKey> {
                            signInEntry(launcher, signInFactory)
                            homeEntry(navigator, timelineFactory)
                            hashtagEntry(navigator, timelineFactory)
                            bookmarksEntry(navigator, timelineFactory)
                            notificationsEntry(navigator, notificationsFactory)
                            searchEntry(navigator, searchFactory)
                            directMessagesEntry(navigator, messagesFactory)
                            chatEntry(navigator, chatFactory, null)
                            profileEntry(navigator, profileFactory)
                            listenHistoryEntry(navigator, listenHistoryFactory)
                            editProfileEntry(navigator, profileFactory, null)
                            threadEntry(navigator, threadFactory)
                            engagementEntry(navigator, engagementFactory)
                            composeEntry(
                                navigator = navigator,
                                factory = composeFactory,
                                onPublished = { account, post -> published += account to post },
                                onNotice = { notices += it },
                            )
                            scrobbleEntry(
                                navigator = navigator,
                                factory = scrobbleFactory,
                                offerFactory = offerFactory,
                                accountHandle = null,
                            )
                            settingsEntry(navigator, settingsFactory)
                            autoScrobbleSettingsEntry(autoScrobbleFactory)
                            mediaEntry(navigator, mediaFactory, null)
                        },
                )
            }
        }
    }

    @Test
    fun `sign in shows the sign in screen`() {
        showEntry(SignIn)
        compose.onNodeWithText("> connect to your server").assertIsDisplayed()
        compose.onNodeWithContentDescription("connect").assertIsNotEnabled()
    }

    @Test
    fun `sign in opens the browser at the address the sign in returns`() {
        showEntry(SignIn, signInResult = BeginResult.OpenBrowser(url = "https://example.social/authorize"))
        compose.onNode(hasSetTextAction()).performTextInput("example.social")
        compose.onNodeWithContentDescription("connect").performClick()
        compose.waitUntil { opened.isNotEmpty() }
        assertEquals(listOf("https://example.social/authorize"), opened)
    }

    @Test
    fun `sign in again starts the sign in for the server`() {
        showEntry(
            SignInAgain("https://example.social"),
            signInResult = BeginResult.OpenBrowser(url = "https://example.social/authorize"),
        )
        compose.waitUntil { opened.isNotEmpty() }
        assertEquals(listOf("https://example.social/authorize"), opened)
        compose.onNode(hasSetTextAction()).assertTextContains("https://example.social")
    }

    @Test
    fun `home shows the home timeline`() {
        showEntry(Home("a"))
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("home").assertCountEquals(1)
    }

    @Test
    fun `hashtag shows the timeline of the tag under its heading`() {
        showEntry(Hashtag("a", "wired"), timelineKind = TimelineKind.Hashtag("wired"))
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        compose.onNodeWithText("> #wired").assertIsDisplayed()
    }

    @Test
    fun `the bookmarks entry shows the bookmarked posts`() {
        showEntry(Bookmarks("a"), timelineKind = TimelineKind.Bookmarks)
        compose.onNodeWithText("> bookmarks").assertIsDisplayed()
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
    }

    @Test
    fun `a post of the home timeline opens its thread`() {
        showEntry(Home("a"))
        // Tap the words themselves: the middle of the whole card is one of its action buttons.
        compose.onNodeWithText("Hello timeline", useUnmergedTree = true).performClick()
        compose.onNodeWithText("> thread").assertIsDisplayed()
    }

    @Test
    fun `the thread's back button goes back to the timeline`() {
        showEntry(Home("a"))
        compose.onNodeWithText("Hello timeline", useUnmergedTree = true).performClick()
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("> thread").assertDoesNotExist()
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
    }

    @Test
    fun `notifications shows the account's notifications`() {
        showEntry(Notifications("a"))
        compose.onNodeWithText("Lain followed you").assertIsDisplayed()
    }

    @Test
    fun `a follow in the notifications opens the profile`() {
        showEntry(Notifications("a"))
        compose.onNodeWithText("Lain followed you").performClick()
        compose.onNodeWithText("About me").assertIsDisplayed()
    }

    @Test
    fun `search shows the search field`() {
        showEntry(Search("a"))
        compose.onNodeWithText("accounts, #tags, posts…").assertIsDisplayed()
    }

    @Test
    fun `direct messages shows the conversations of a server without chats`() {
        showEntry(DirectMessages("a"))
        compose.onNodeWithText("Hello direct").assertIsDisplayed()
        compose.onNodeWithContentDescription("chats").assertDoesNotExist()
    }

    @Test
    fun `direct messages shows the chats of a server with chats`() {
        showEntry(DirectMessages("a"), hasChats = true)
        compose.onNodeWithText("Hello chat").assertIsDisplayed()
        compose.onNodeWithContentDescription("chats").assertIsSelected()
    }

    @Test
    fun `a conversation of the direct messages opens its thread`() {
        showEntry(DirectMessages("a"))
        compose.onNodeWithText("Hello direct").performClick()
        compose.onNodeWithText("> thread").assertIsDisplayed()
    }

    @Test
    fun `a chat of the direct messages opens the chat`() {
        showEntry(DirectMessages("a"), hasChats = true)
        compose.onNodeWithText("Hello chat").performClick()
        compose.onNode(hasSetTextAction()).assertIsDisplayed()
    }

    @Test
    fun `chat shows the messages of the chat and a field to write the next one`() {
        showEntry(Chat("a", "c1"))
        compose.onNodeWithText("Hello chat").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertIsDisplayed()
    }

    @Test
    fun `the chat shows the active account's handle`() {
        val active = account("1")
        val timelineFactory = timelineViewModelFactory()
        val messagesFactory = messagesViewModelFactory(hasChats = true)
        val chatFactory = chatViewModelFactory()
        compose.setContent {
            WiredTheme {
                WiredDroidApp(
                    state = shellState(listOf(active)),
                    onSwitchAccount = {},
                    onSignOut = {},
                    timelineViewModelFactory = timelineFactory,
                    messagesViewModelFactory = messagesFactory,
                    chatViewModelFactory = chatFactory,
                )
            }
        }
        // The bottom bar's tab comes after any same-named screen content.
        compose.onAllNodesWithText("dms").onLast().performClick()
        compose.waitUntilAtLeastOneExists(hasText("Hello chat"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Hello chat").performClick()
        compose.waitUntilAtLeastOneExists(hasSetTextAction(), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText(active.handle.toString()).assertIsDisplayed()
    }

    @Test
    fun `profile of the account itself shows its bio, posts and an edit button but no follow button`() {
        showEntry(Profile("a", "1"))
        compose.onNodeWithText("About me").assertIsDisplayed()
        compose.onNodeWithText("Profile 1").assertIsDisplayed()
        compose.onNodeWithText("Hello profile").assertIsDisplayed()
        compose.onNodeWithContentDescription("neither of you follows the other").assertDoesNotExist()
        compose.onNodeWithContentDescription("edit profile").assertIsDisplayed()
    }

    @Test
    fun `profile of another account offers to follow it and not to edit it`() {
        showEntry(Profile("a", "2"), profileAccountId = "2")
        compose.onNodeWithText("Profile 2").assertIsDisplayed()
        compose.onNodeWithContentDescription("neither of you follows the other").assertIsDisplayed()
        compose.onNodeWithContentDescription("edit profile").assertDoesNotExist()
    }

    @Test
    fun `the own profile opens the editor and cancelling goes back to the profile`() {
        showEntry(Profile("a", "1"))
        compose.onNodeWithContentDescription("edit profile").performClick()
        compose.onNodeWithText("> edit profile").assertIsDisplayed()
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("> edit profile").assertDoesNotExist()
        compose.onNodeWithText("About me").assertIsDisplayed()
    }

    @Test
    fun `edit profile shows the editor`() {
        showEntry(EditProfile("a"))
        compose.waitUntilAtLeastOneExists(hasText("Lain"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> edit profile").assertIsDisplayed()
    }

    @Test
    fun `a post of a profile opens its thread`() {
        showEntry(Profile("a", "1"))
        // Tap the words themselves: the middle of the whole card is one of its action buttons.
        compose.onNodeWithText("Hello profile", useUnmergedTree = true).performClick()
        compose.onNodeWithText("> thread").assertIsDisplayed()
    }

    @Test
    fun `listen history shows the listens of the profile`() {
        showEntry(ListenHistory("a", "1"))
        compose.waitUntilAtLeastOneExists(hasText("♪ Duvet"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> listens").assertIsDisplayed()
        compose.onNodeWithText("♪ Duvet").assertIsDisplayed()
    }

    @Test
    fun `the listen history goes back to the profile`() {
        showEntry(ListenHistory("a", "1"), root = Profile("a", "1"))
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("> listens").assertDoesNotExist()
        compose.onNodeWithText("About me").assertIsDisplayed()
    }

    @Test
    fun `thread shows the posts around its focus`() {
        showEntry(Thread("a", "11"))
        compose.onNodeWithText("> thread").assertIsDisplayed()
        compose.onNodeWithText("Hello focus").assertIsDisplayed()
        compose.onNodeWithText("Hello reply").assertIsDisplayed()
    }

    @Test
    fun `replying in a thread opens the composer for the focus`() {
        showEntry(Thread("a", "11"))
        compose.onNodeWithText("Hello focus").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("reply 1").onFirst().performClick()
        compose.onNodeWithText("> new post").assertIsDisplayed()
    }

    @Test
    fun `engagement shows who favourited the post`() {
        showEntry(Engagement("a", "11", EngagementKind.Favourites))
        compose.waitUntilAtLeastOneExists(hasText("Ada"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> favourited by").assertIsDisplayed()
        compose.onNodeWithText("Ada").assertIsDisplayed()
    }

    @Test
    fun `an account of the engagement list opens its profile`() {
        showEntry(Engagement("a", "11", EngagementKind.Favourites))
        compose.waitUntilAtLeastOneExists(hasText("Ada"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Ada").performClick()
        compose.onNodeWithText("About me").assertIsDisplayed()
    }

    @Test
    fun `compose shows the composer`() {
        showEntry(Compose("a", null))
        compose.onNodeWithText("> new post").assertIsDisplayed()
        compose.onNodeWithContentDescription("send").assertIsNotEnabled()
    }

    @Test
    fun `compose passes the quoted post's id to the composer`() {
        showEntry(Compose("a", null, "q1"), quoteId = "q1")
        compose.waitUntilAtLeastOneExists(
            hasText("Hello quoted"),
            timeoutMillis = WAIT_MILLIS,
        )
        compose.onNodeWithText("> quote").assertIsDisplayed()
    }

    @Test
    fun `the composer opened from the timeline goes back to it once the post was sent`() {
        showEntry(Home("a"))
        compose.onNodeWithContentDescription("post").performClick()
        compose.onNodeWithText("> new post").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("Hello world")
        compose.onNodeWithContentDescription("send").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Hello timeline"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> new post").assertDoesNotExist()
        assertEquals(listOf("a" to SampleData.post()), published)
        assertEquals(listOf("posted"), notices)
    }

    @Test
    fun `the composer stays and says so when the post could not be sent`() {
        showEntry(Home("a"), sendResult = Outcome.Failure(SessionError.NotFound))
        compose.onNodeWithContentDescription("post").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Hello world")
        compose.onNodeWithContentDescription("send").performClick()
        compose.waitUntilAtLeastOneExists(hasText("couldn’t send: not found"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> new post").assertIsDisplayed()
    }

    @Test
    fun `the composer goes back to the timeline when it is closed`() {
        showEntry(Home("a"))
        compose.onNodeWithContentDescription("post").performClick()
        compose.onNodeWithContentDescription("close").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            compose.onAllNodesWithText("> new post").fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithText("> new post").assertDoesNotExist()
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
    }

    @Test
    fun `scrobble shows the scrobble form`() {
        showEntry(Scrobble("a"))
        compose.onNodeWithText("> scrobble").assertIsDisplayed()
        // The app's own strings must not override the form's labels.
        compose.onNodeWithText("title").assertIsDisplayed()
    }

    @Test
    fun `the scrobble form goes back to the timeline when it is closed`() {
        showEntry(Scrobble("a"), root = Home("a"))
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("> scrobble").assertDoesNotExist()
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
    }

    @Test
    fun `the scrobble form offers auto-scrobble once`() {
        showEntry(Scrobble("a"), offerOptIn = AutoScrobbleOptIn.Undecided)
        compose.onNodeWithText("> auto-scrobble?").assertIsDisplayed()
        compose.onNodeWithText("[no thanks]").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("> auto-scrobble?").assertDoesNotExist()
        compose.onNodeWithText("> scrobble").assertIsDisplayed()
    }

    @Test
    fun `saying yes opens its settings`() {
        showEntry(Scrobble("a"), offerOptIn = AutoScrobbleOptIn.Undecided)
        compose.onNodeWithText("[yes]").performClick()
        compose.waitUntilAtLeastOneExists(hasText("> notification access"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> notification access").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `settings shows the settings screen`() {
        showEntry(Settings)
        compose.onNodeWithText("> theme").assertIsDisplayed()
    }

    @Test
    fun `the settings' back button goes back`() {
        showEntry(Settings, root = Home("a"))
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("> theme").assertDoesNotExist()
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
    }

    @Test
    fun `auto-scrobble settings show the switch`() {
        showEntry(AutoScrobbleSettings)
        compose.onNodeWithText("> auto-scrobble").assertIsDisplayed()
    }

    @Test
    fun `settings open auto-scrobble`() {
        showEntry(Settings)
        compose.onNodeWithText("[auto-scrobble]").performScrollTo().performClick()
        compose.onNodeWithText("> notification access").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `media shows the viewer with the position of the attachment`() {
        showEntry(Media("a", "1", 0))
        compose.waitUntilAtLeastOneExists(hasText("can’t show this here"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("can’t show this here").assertIsDisplayed()
        compose.onNodeWithText("> media 1/1").assertIsDisplayed()
    }

    @Test
    fun `media closes by going back`() {
        showEntry(Media("a", "1", 0), root = Notifications("a"))
        compose.waitUntilAtLeastOneExists(hasText("> media 1/1"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("Lain followed you").assertIsDisplayed()
    }
}

/** How long a test lets a view model do its work on its own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L
