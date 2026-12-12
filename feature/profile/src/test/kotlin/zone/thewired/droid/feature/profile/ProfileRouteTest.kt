package zone.thewired.droid.feature.profile

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.core.ui.post.PostNavigation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ProfileRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private var session = FakeAccountSession(account = key)
    private val went = mutableListOf<String>()
    private val opened = mutableListOf<String>()
    private val reader = ProfileFixtures.author(id = "9", displayName = "Reader")

    private val navigation =
        ProfileNavigation(
            post =
                PostNavigation(
                    onOpenThread = { went += "thread $it" },
                    onOpenProfile = { went += "profile $it" },
                    onOpenMedia = { postId, index -> went += "media $postId $index" },
                    onReply = { went += "reply $it" },
                    onQuote = { went += "quote $it" },
                    onOpenEngagement = { postId, kind -> went += "engagement $postId $kind" },
                    onOpenHashtag = { went += "hashtag $it" },
                    onEdit = { went += "edit $it" },
                ),
            onEditProfile = { went += "edit" },
            onMessage = { went += "message $it" },
            onMention = { went += "mention $it" },
            onOpenListens = { went += "listens $it" },
            onOpenFollowList = { id, kind -> went += "list $id $kind" },
            onModerate = { opened += it },
        )

    private fun newStore() =
        PostStore(sessions = SessionProvider { session }, scope = CoroutineScope(SupervisorJob()), log = compose.log)

    private fun show(
        posts: List<Post> = listOf(ProfileFixtures.post("1")),
        note: String = "<p>Present day, present time</p>",
        accountId: String = "7",
        isUriOpenable: Boolean = true,
        awaitedText: String = "Hello profile 1",
    ) {
        session.profiles.profile = { Outcome.Success(ProfileFixtures.profile(note = note)) }
        session.profiles.relationship = { Outcome.Success(ProfileFixtures.relationship(accountId = it)) }
        session.profiles.posts = { _, _ -> Outcome.Success(Page(posts, next = null, previous = null)) }
        val viewModel =
            ProfileViewModel(
                account = key.storageKey,
                accountId = accountId,
                sessions = SessionProvider { session },
                store = newStore(),
                log = compose.log,
            )
        val uriHandler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    require(isUriOpenable) { "Nothing opens $uri" }
                    opened += uri
                }
            }
        compose.setContent {
            CompositionLocalProvider(
                LocalUriHandler provides uriHandler,
                LocalAccountCapabilities provides session.capabilities,
            ) {
                WiredTheme {
                    ProfileRoute(
                        account = key.storageKey,
                        accountId = accountId,
                        navigation = navigation,
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                    )
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText(awaitedText, substring = true), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `shows the profile and its posts`() {
        show()
        compose.onNodeWithText("Present day, present time").assertIsDisplayed()
        compose.onNodeWithContentDescription("neither of you follows the other").assertIsDisplayed()
        assertTrue("profile 7" in session.profiles.calls && "relationship 7" in session.profiles.calls)
    }

    @Test
    fun `follows the account and shows that it is followed`() {
        session.profiles.setFollowing = { _, _ -> Outcome.Success(ProfileFixtures.relationship(isFollowing = true)) }
        show()
        compose.onNodeWithContentDescription("neither of you follows the other").performClick()
        compose.onNodeWithText("follow").performClick()
        compose.waitUntilAtLeastOneExists(
            hasContentDescription("you follow them; they don’t follow you"),
            timeoutMillis = WAIT_MILLIS,
        )
        assertEquals("setFollowing 7 true", session.profiles.calls.last { it.startsWith("setFollowing") })
    }

    @Test
    fun `the mute glyph reaches the view model`() {
        session.profiles.setMuting = { id, _ ->
            Outcome.Success(ProfileFixtures.relationship(accountId = id).copy(isMuting = true))
        }
        show()
        compose.onNodeWithContentDescription("mute").performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("unmute"), timeoutMillis = WAIT_MILLIS)
        assertTrue("setMuting 7 true" in session.profiles.calls)
    }

    @Test
    fun `the menu's block reaches the view model`() {
        session.profiles.setBlocking = { id, _ ->
            Outcome.Success(ProfileFixtures.relationship(accountId = id).copy(isBlocking = true))
        }
        show()
        compose.onNodeWithContentDescription("neither of you follows the other").performClick()
        compose.onNodeWithText("block").performClick()
        compose.onNodeWithText("[block]").performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("you block them"), timeoutMillis = WAIT_MILLIS)
        assertTrue("setBlocking 7 true" in session.profiles.calls)
    }

    @Test
    fun `says so when a follow fails`() {
        session.profiles.setFollowing = { _, _ -> Outcome.Failure(SessionError.NotFound) }
        show()
        compose.onNodeWithContentDescription("neither of you follows the other").performClick()
        compose.onNodeWithText("follow").performClick()
        compose.waitUntilAtLeastOneExists(hasText("that did not work: not found"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("neither of you follows the other").assertIsDisplayed()
    }

    @Test
    fun `loads the profile again after it failed`() {
        session.profiles.profile = { Outcome.Failure(SessionError.NotFound) }
        session.profiles.posts = { _, _ -> Outcome.Success(Page(listOf(ProfileFixtures.post("1")), null, null)) }
        val viewModel =
            ProfileViewModel(
                account = key.storageKey,
                accountId = "7",
                sessions = SessionProvider { session },
                store = newStore(),
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                ProfileRoute(
                    account = key.storageKey,
                    accountId = "7",
                    navigation = navigation,
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        val failure = hasText("couldn’t load profile", substring = true)
        compose.waitUntilAtLeastOneExists(failure, timeoutMillis = WAIT_MILLIS)
        session.profiles.profile = { Outcome.Success(ProfileFixtures.profile()) }
        session.profiles.relationship = { Outcome.Success(ProfileFixtures.relationship(accountId = it)) }
        compose.onNodeWithContentDescription("retry").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Present day", substring = true), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `opens the thread of the post that was tapped`() {
        show()
        compose.onNodeWithText("Hello profile 1").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("thread 1"), went)
    }

    @Test
    fun `opens the composer for a reply`() {
        show()
        compose.onNodeWithContentDescription("reply 1").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("reply 1"), went)
    }

    @Test
    fun `opens the profile of the author of a boosted post`() {
        show(posts = listOf(ProfileFixtures.post("1", author = reader)))
        compose.onNodeWithContentDescription("Reader").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("profile 9"), went)
    }

    @Test
    fun `opens the media of a post`() {
        val withMedia = ProfileFixtures.post("1").copy(media = SampleData.post("1").media)
        show(posts = listOf(withMedia))
        compose.onNodeWithContentDescription("A sample picture").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("media 1 0"), went)
    }

    @Test
    fun `opens a hashtag of the bio`() {
        val note = """<p>See <a href="https://x.example/tags/wired" rel="tag">#wired</a></p>"""
        show(note = note, awaitedText = "See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("hashtag wired"), went)
    }

    @Test
    fun `opens a web address of the bio outside the app`() {
        show(note = """<p>See <a href="https://x.example/p">page</a></p>""", awaitedText = "See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { opened.isNotEmpty() }
        assertEquals(listOf("https://x.example/p"), opened)
    }

    @Test
    fun `says so when nothing can open a web address`() {
        show(note = """<p>See <a href="https://x.example/p">page</a></p>""", isUriOpenable = false, awaitedText = "See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntilAtLeastOneExists(hasText("nothing here can open that address"), timeoutMillis = WAIT_MILLIS)
        assertEquals(emptyList(), opened)
    }

    @Test
    fun `shows the own profile without a follow button`() {
        show(accountId = key.userId)
        compose.onNodeWithContentDescription("neither of you follows the other").assertDoesNotExist()
        assertTrue("profile ${key.userId}" in session.profiles.calls)
        assertTrue(session.profiles.calls.none { it.startsWith("relationship") })
    }

    @Test
    fun `opens the editor from the own profile`() {
        show(accountId = key.userId)
        compose.onNodeWithContentDescription("edit profile").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("edit"), went)
    }

    @Test
    fun `the message button goes where the navigation says, with the handle`() {
        show()
        compose.waitUntilAtLeastOneExists(hasContentDescription("message"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("message").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("message @lain@example.com"), went)
    }

    @Test
    fun `the mention button goes where the navigation says`() {
        show()
        compose.waitUntilAtLeastOneExists(hasContentDescription("mention"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("mention").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("mention @lain@example.com"), went)
    }

    @Test
    fun `a count opens the list of the shown account`() {
        show()
        compose.waitUntilAtLeastOneExists(hasText("30 followers"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("30 followers").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("list 7 Followers"), went)
    }

    @Test
    fun `a tab reloads the list with its filter`() {
        show()
        compose.waitUntilAtLeastOneExists(hasContentDescription("pinned"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("pinned").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "posts 7 null Pinned" in session.profiles.calls }
        compose.waitUntilAtLeastOneExists(hasContentDescription("pinned") and isSelected(), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `opens every listen of the profile`() {
        session = FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.Scrobbles)))
        session.scrobbles.scrobbles = { _, _ ->
            Outcome.Success(Page(listOf(SampleData.scrobble()), next = null, previous = null))
        }
        show()
        compose.waitUntilAtLeastOneExists(hasText("[all listens]"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("[all listens]").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("listens 7"), went)
    }

    @Test
    fun `moderate opens the account's admin page`() {
        session = FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.AdminUsers)))
        show()
        compose.onNodeWithText("[moderate]").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { opened.isNotEmpty() }
        assertEquals(listOf("7"), opened)
    }

    @Test
    fun `pulling down loads the profile and the posts again`() {
        show()
        compose.waitUntilAtLeastOneExists(hasText("Present day", substring = true), timeoutMillis = WAIT_MILLIS)
        compose.onRoot().performTouchInput { swipeDown(startY = top + PULL_START, endY = bottom) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            session.profiles.calls.count { it == "profile 7" } == 2 &&
                session.profiles.calls.count { it.startsWith("posts 7") } == 2
        }
    }

    @Test
    fun `loads the profile again when the route leaves the screen and comes back`() {
        session.profiles.profile = { Outcome.Success(ProfileFixtures.profile()) }
        session.profiles.relationship = { Outcome.Success(ProfileFixtures.relationship(accountId = it)) }
        session.profiles.posts = { _, _ -> Outcome.Success(Page(listOf(ProfileFixtures.post("1")), null, null)) }
        val viewModel =
            ProfileViewModel(
                account = key.storageKey,
                accountId = "7",
                sessions = SessionProvider { session },
                store = newStore(),
                log = compose.log,
            )
        val shown = mutableStateOf(true)
        compose.setContent {
            WiredTheme {
                if (shown.value) {
                    ProfileRoute(
                        account = key.storageKey,
                        accountId = "7",
                        navigation = navigation,
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                    )
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Present day", substring = true), timeoutMillis = WAIT_MILLIS)
        assertEquals(1, session.profiles.calls.count { it == "profile 7" })
        compose.runOnIdle { shown.value = false }
        compose.runOnIdle { shown.value = true }
        // The wait below only watches the fake, which never lets the screen see the new value.
        compose.waitForIdle()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { session.profiles.calls.count { it == "profile 7" } == 2 }
        compose.waitUntilAtLeastOneExists(hasText("Present day", substring = true), timeoutMillis = WAIT_MILLIS)
    }
}

/** How long a test lets the view model and the pager do their work on their own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Where a pull starts, below the top edge, so the whole gesture stays inside the screen. */
private const val PULL_START = 100f
