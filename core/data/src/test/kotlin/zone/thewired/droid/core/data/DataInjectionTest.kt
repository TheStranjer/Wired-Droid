package zone.thewired.droid.core.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.data.TestDoubles.FakeAdapter
import zone.thewired.droid.core.data.TestDoubles.account
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.listens.LatestListens
import zone.thewired.droid.core.data.listens.ShownListens
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.signin.CompleteResult
import zone.thewired.droid.core.data.signin.RedirectUri
import zone.thewired.droid.core.data.signin.SignInCoordinator
import zone.thewired.droid.core.data.timeline.RoomTimelineAnchors
import zone.thewired.droid.core.data.timeline.RoomTimelineCache
import zone.thewired.droid.core.data.timeline.TimelineAnchors
import zone.thewired.droid.core.data.timeline.TimelineCache
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.testing.SampleData
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class DataInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var repository: AccountRepository

    @Inject
    lateinit var provider: SessionProvider

    @Inject
    lateinit var coordinator: SignInCoordinator

    @Inject
    lateinit var unread: UnreadNotifications

    @Inject
    lateinit var posts: PostStore

    @Inject
    lateinit var samePosts: PostStore

    @Inject
    lateinit var listens: LatestListens

    @Inject
    lateinit var shownListens: ShownListens

    @Inject
    lateinit var cache: TimelineCache

    @Inject
    lateinit var anchors: TimelineAnchors

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides the room timeline anchors`() {
        assertTrue(anchors is RoomTimelineAnchors)
    }

    @Test
    fun `hilt provides the room timeline cache`() {
        assertTrue(cache is RoomTimelineCache)
    }

    @Test
    fun `hilt provides a sign in coordinator with nothing pending`() =
        runTest {
            assertEquals(CompleteResult.NothingPending, coordinator.complete("app://oauth?code=c"))
        }

    @Test
    fun `hilt provides a repository and a provider that work together`() =
        runTest {
            val alice = account("1")
            repository.add(alice, "token-a")
            assertEquals(listOf(alice), repository.accounts.first())
            assertEquals(alice.key, provider.session(alice.key)?.account)
        }

    @Test
    fun `hilt provides unread counts that start at zero`() =
        runTest {
            assertEquals(0, unread.count(SampleData.accountKey()).first())
        }

    @Test
    fun `hilt provides one post store`() {
        assertSame(posts, samePosts)
        assertEquals(emptyMap(), posts.overrides(SampleData.accountKey()).value)
        assertEquals(emptySet(), posts.deleted(SampleData.accountKey()).value)
        assertNotNull(posts.listens)
    }

    @Test
    fun `hilt provides shown listens that start empty`() =
        runTest {
            assertEquals(emptyMap(), shownListens.shown(SampleData.accountKey()).first())
        }

    @Test
    fun `hilt provides latest listens that start empty`() =
        runTest {
            assertEquals(emptyMap(), listens.latest(SampleData.accountKey()).first())
        }

    @Module
    @InstallIn(SingletonComponent::class)
    object RegistryModule {
        @Provides
        fun logSink(): LogSink = LogSink { _, _, _ -> }

        @Provides
        fun registry(): ProtocolRegistry = ProtocolRegistry(setOf(FakeAdapter()))

        @Provides
        @RedirectUri
        fun redirectUri(
            @ApplicationContext context: Context,
        ): String = "${context.packageName}://oauth"
    }
}
