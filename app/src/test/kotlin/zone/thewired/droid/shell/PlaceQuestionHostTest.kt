package zone.thewired.droid.shell

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.ComposeTestDoubles.composeViewModelFactory
import zone.thewired.droid.PlaceTestDoubles
import zone.thewired.droid.ProfileTestDoubles.profileViewModelFactory
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.notificationsViewModelFactory
import zone.thewired.droid.TestDoubles.shellState
import zone.thewired.droid.TestDoubles.threadViewModelFactory
import zone.thewired.droid.TestDoubles.timelinePost
import zone.thewired.droid.TestDoubles.timelineViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Boost
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.navigation.Home
import zone.thewired.droid.navigation.NavigationTracker
import zone.thewired.droid.navigation.Tab
import zone.thewired.droid.navigation.Thread
import zone.thewired.droid.navigation.WiredDroidApp
import zone.thewired.droid.place.ReadingPlaceSync
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The question about a place read elsewhere, asked and answered in the running app. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlaceQuestionHostTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = account("1").key
    private val session = FakeAccountSession(key, Capabilities(setOf(Capability.HomeMarker)))
    private val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
    private val tracker = NavigationTracker()
    private var now = Instant.fromEpochSeconds(1_700_000_000)

    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }

    /** The post the server returns for the marker's entry, or null when it cannot be fetched. */
    private var asked: Post? = null

    /** The server's home marker, or null while it was never set. */
    private var onServer: Marker? = null

    private val sessions = SessionProvider { session }
    private val markers = PlaceTestDoubles.markers(sessions, scope, compose.log)
    private val sync =
        ReadingPlaceSync(
            sources = PlaceTestDoubles.sources(sessions, markers, scope),
            clock = clock,
            scope = scope,
            log = compose.log,
        )

    @After
    fun tearDown() {
        scope.cancel()
    }

    private fun show() {
        session.timelines.post = { _ -> asked?.let { Outcome.Success(it) } ?: Outcome.Failure(SessionError.NotFound) }
        session.timelines.homeMarker = { Outcome.Success(onServer) }
        val posts = (1..POSTS).map { timelinePost().copy(id = "$it", content = "<p>Hello $it</p>") }
        val timelineFactory = timelineViewModelFactory(posts = posts, markers = markers)
        val notificationsFactory = notificationsViewModelFactory()
        val profileFactory = profileViewModelFactory("2")
        val composeFactory = composeViewModelFactory()
        val threadFactory = threadViewModelFactory()
        compose.setContent {
            WiredTheme {
                WiredDroidApp(
                    state = shellState(listOf(account("1"))),
                    onSwitchAccount = {},
                    onSignOut = {},
                    navigationTracker = tracker,
                    placeSync = sync,
                    timelineViewModelFactory = timelineFactory,
                    notificationsViewModelFactory = notificationsFactory,
                    profileViewModelFactory = profileFactory,
                    composeViewModelFactory = composeFactory,
                    threadViewModelFactory = threadFactory,
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Hello 1"), timeoutMillis = WAIT_MILLIS)
    }

    /** Moves the server's marker to the post [TARGET] at [version], then leaves the app and comes back. */
    private fun comeBack(version: Long) {
        onServer = Marker(lastReadId = "$TARGET", version = version)
        compose.runOnIdle {
            now += 1.minutes
            sync.onForeground()
        }
        compose.waitForIdle()
    }

    /** Opens the notifications tab and the profile of who followed, so the reader is in the middle. */
    private fun readAProfile() {
        compose.onAllNodesWithText("notifs").onLast().performClick()
        compose.onNodeWithText("Lain followed you").performClick()
        compose.waitForIdle()
        assertEquals(
            2,
            tracker.snapshot.value.stacks
                .getValue(Tab.Notifications)
                .size,
        )
    }

    /** The back stack of the home tab. */
    private fun homeStack(): List<NavKey> =
        tracker.snapshot.value.stacks
            .getValue(Tab.Home)

    private fun assertNoQuestion() {
        compose.onNodeWithText(TITLE).assertDoesNotExist()
    }

    @Test
    fun `going there selects home at the place and keeps the other tabs' screens`() {
        show()
        readAProfile()
        comeBack(version = 2)
        compose.onNodeWithText(TITLE).assertIsDisplayed()
        compose.onNodeWithContentDescription("Go there").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Hello $TARGET"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Hello $TARGET").assertIsDisplayed()
        compose.onAllNodesWithText("home").onLast().assertIsSelected()
        assertNoQuestion()
        assertEquals(
            2,
            tracker.snapshot.value.stacks
                .getValue(Tab.Notifications)
                .size,
        )
    }

    @Test
    fun `going there closes what was open above the home timeline`() {
        show()
        compose.onNodeWithContentDescription("post").performClick()
        compose.waitForIdle()
        comeBack(version = 2)
        compose.onNodeWithContentDescription("Go there").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Hello $TARGET"), timeoutMillis = WAIT_MILLIS)
        assertEquals(
            1,
            tracker.snapshot.value.stacks
                .getValue(Tab.Home)
                .size,
        )
    }

    @Test
    fun `going there opens the thread of the post over home, and back lands on home at the place`() {
        asked = timelinePost().copy(id = "p1")
        show()
        readAProfile()
        comeBack(version = 2)
        compose.onNodeWithContentDescription("Go there").performClick()
        compose.waitForIdle()
        assertEquals(listOf(Home(key.storageKey), Thread(key.storageKey, "p1")), homeStack())
        assertEquals(Tab.Home, tracker.snapshot.value.selectedTab)
        assertNoQuestion()
        compose.onNodeWithContentDescription("back").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Hello $TARGET"), timeoutMillis = WAIT_MILLIS)
        assertEquals(listOf<NavKey>(Home(key.storageKey)), homeStack())
    }

    @Test
    fun `going there to a boost opens the thread of the boosted post, not of the boost`() {
        val sample = timelinePost()
        asked = sample.copy(id = "p1", boost = Boost(id = "b9", by = sample.author, createdAt = sample.createdAt))
        show()
        readAProfile()
        comeBack(version = 2)
        compose.onNodeWithContentDescription("Go there").performClick()
        compose.waitForIdle()
        assertEquals(listOf(Home(key.storageKey), Thread(key.storageKey, "p1")), homeStack())
    }

    @Test
    fun `going there opens no thread when the post could not be fetched`() {
        show()
        readAProfile()
        comeBack(version = 2)
        compose.onNodeWithContentDescription("Go there").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Hello $TARGET"), timeoutMillis = WAIT_MILLIS)
        assertEquals(listOf<NavKey>(Home(key.storageKey)), homeStack())
    }

    @Test
    fun `staying keeps the screen, and only a newer marker asks again`() {
        show()
        readAProfile()
        comeBack(version = 2)
        compose.onNodeWithContentDescription("Stay here").performClick()
        compose.waitForIdle()
        assertNoQuestion()
        assertEquals(Tab.Notifications, tracker.snapshot.value.selectedTab)
        comeBack(version = 2)
        assertNoQuestion()
        comeBack(version = 3)
        compose.onNodeWithText(TITLE).assertIsDisplayed()
    }
}

/** The title of the question, drawn as a prompt. */
private const val TITLE = "> You read further on another device"

/** Enough posts to fill several screens. */
private const val POSTS = 30

/** The post read on the other device, well below the first screen. */
private const val TARGET = 25

/** How long a test lets the view models and the pager work before it gives up. */
private const val WAIT_MILLIS = 10_000L
