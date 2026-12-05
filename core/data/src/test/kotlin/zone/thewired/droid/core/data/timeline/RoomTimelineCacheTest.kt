package zone.thewired.droid.core.data.timeline

import android.content.Context
import androidx.paging.testing.asSnapshot
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.database.PostCodec
import zone.thewired.droid.core.database.TimelineCursorEntity
import zone.thewired.droid.core.database.TimelineDao
import zone.thewired.droid.core.database.TimelinePostEntity
import zone.thewired.droid.core.database.WiredDatabase
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class RoomTimelineCacheTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private lateinit var database: WiredDatabase
    private lateinit var dao: TimelineDao
    private lateinit var cache: RoomTimelineCache
    private val time = Instant.fromEpochSeconds(1_700_000_000)
    private val clock =
        object : Clock {
            override fun now(): Instant = time
        }
    private val key = SampleData.accountKey()
    private val other = key.copy(userId = "2")
    private val asked = mutableListOf<Cursor?>()
    private val fetch: suspend (Cursor?) -> Outcome<Page<Post>> = { cursor ->
        asked += cursor
        Outcome.Failure(SessionError.NotFound)
    }

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WiredDatabase::class.java).build()
        dao = database.timelineDao()
        cache = RoomTimelineCache(database, clock, diagnostics.log)
    }

    @After
    fun close() {
        database.close()
    }

    private fun row(
        id: String,
        position: Long,
        account: AccountKey = key,
        timeline: String = "home",
        payload: String = PostCodec.encode(SampleData.post(id)),
    ) = TimelinePostEntity(
        account = account.storageKey,
        timeline = timeline,
        postId = id,
        position = position,
        payload = payload,
    )

    private fun cursor(account: AccountKey = key) =
        TimelineCursorEntity(
            account = account.storageKey,
            timeline = "home",
            next = null,
            nextPosition = 10,
            refreshedAtMillis = time.toEpochMilliseconds(),
        )

    private suspend fun read(
        account: AccountKey = key,
        timeline: String = "home",
    ): List<TimelinePostEntity> = dao.posts(account = account.storageKey, timeline = timeline, limit = 10, offset = 0)

    private suspend fun snapshot(): List<Post> = cache.pages(key, "home", fetch).asSnapshot()

    @Test
    fun `shows the saved posts without asking the server when they are fresh`() =
        runTest {
            dao.replace(listOf(row("a", 0), row("b", 1)), cursor())
            assertEquals(listOf(SampleData.post("a"), SampleData.post("b")), snapshot())
            assertEquals(emptyList(), asked)
        }

    @Test
    fun `skips a saved row it cannot read`() =
        runTest {
            dao.replace(listOf(row("a", 0), row("x", 1, payload = "garbage"), row("b", 2)), cursor())
            assertEquals(listOf(SampleData.post("a"), SampleData.post("b")), snapshot())
        }

    @Test
    fun `keeps accounts apart`() =
        runTest {
            dao.insertPosts(listOf(row("z", 0, account = other)))
            dao.replace(listOf(row("a", 0)), cursor())
            assertEquals(listOf(SampleData.post("a")), snapshot())
        }

    /** Saves a fresh timeline of 30 posts, keyed by their positions, with the reader at [anchorKey]. */
    private suspend fun saveLongTimeline(anchorKey: String?) {
        dao.replace(
            (0..29).map { row(it.toString(), it.toLong()) },
            cursor().copy(nextPosition = 30, anchorKey = anchorKey),
        )
    }

    private fun messages(): List<String> = diagnostics.log.entries.map { it.message }

    @Test
    fun `opens at the saved place`() =
        runTest {
            saveLongTimeline(anchorKey = "25")
            val posts = snapshot()
            assertTrue("saved timeline opens 25 posts down" in messages())
            assertTrue(SampleData.post("25") in posts)
        }

    @Test
    fun `opens at the top without a saved place`() =
        runTest {
            saveLongTimeline(anchorKey = null)
            val posts = snapshot()
            assertTrue("saved timeline opens 0 posts down" in messages())
            assertEquals(SampleData.post("0"), posts.first())
        }

    @Test
    fun `forgets a post in every timeline`() =
        runTest {
            dao.insertPosts(listOf(row("p", 0), row("p", 0, timeline = "local"), row("q", 1)))
            cache.forget(key, "p")
            assertEquals(listOf(row("q", 1)), read())
            assertEquals(emptyList(), read(timeline = "local"))
        }

    @Test
    fun `forgets an account's timelines`() =
        runTest {
            val kept = row("a", 0, account = other)
            dao.insertPosts(listOf(row("a", 0), row("b", 0, timeline = "local"), kept))
            dao.saveCursor(cursor())
            dao.saveCursor(cursor(other))
            cache.forgetAccount(key)
            assertEquals(emptyList(), read())
            assertEquals(emptyList(), read(timeline = "local"))
            assertNull(dao.cursor(key.storageKey, "home"))
            assertEquals(listOf(kept), read(account = other))
            assertEquals(cursor(other), dao.cursor(other.storageKey, "home"))
        }
}
