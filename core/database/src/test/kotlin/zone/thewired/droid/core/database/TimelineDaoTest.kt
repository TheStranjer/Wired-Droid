package zone.thewired.droid.core.database

import android.content.Context
import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class TimelineDaoTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private lateinit var database: WiredDatabase
    private lateinit var dao: TimelineDao

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WiredDatabase::class.java).build()
        dao = database.timelineDao()
    }

    @After
    fun close() {
        database.close()
    }

    private fun post(
        position: Long,
        account: String = "a",
        timeline: String = "home",
        postId: String = position.toString(),
        payload: String = "post $position",
    ) = TimelinePostEntity(
        account = account,
        timeline = timeline,
        postId = postId,
        position = position,
        payload = payload,
    )

    private fun cursor(
        account: String = "a",
        timeline: String = "home",
        next: String? = "older",
        nextPosition: Long = 1,
    ) = TimelineCursorEntity(
        account = account,
        timeline = timeline,
        next = next,
        nextPosition = nextPosition,
        refreshedAtMillis = 1_000,
    )

    private suspend fun read(
        account: String = "a",
        timeline: String = "home",
    ): List<TimelinePostEntity> = dao.posts(account = account, timeline = timeline, limit = 10, offset = 0)

    @Test
    fun `stores and reads a page newest first`() =
        runTest {
            dao.insertPosts(listOf(post(2), post(0), post(1)))
            assertEquals(listOf(post(0), post(1), post(2)), read())
        }

    @Test
    fun `pages the cached posts newest first`() =
        runTest {
            dao.insertPosts(listOf(post(2), post(0), post(1), post(0, timeline = "local")))
            val result =
                database.timelinePagingDao().pagingSource("a", "home").load(
                    PagingSource.LoadParams.Refresh(key = null, loadSize = 2, placeholdersEnabled = false),
                )
            check(result is PagingSource.LoadResult.Page)
            assertEquals(listOf(post(0), post(1)), result.data)
        }

    @Test
    fun `reads one page at a time`() =
        runTest {
            dao.insertPosts((0L..4L).map { post(it) })
            val page = dao.posts(account = "a", timeline = "home", limit = 2, offset = 2)
            assertEquals(listOf(post(2), post(3)), page)
        }

    @Test
    fun `keeps accounts and timelines apart`() =
        runTest {
            val home = post(0)
            val local = post(0, timeline = "local")
            val other = post(0, account = "b")
            dao.insertPosts(listOf(home, local, other))
            assertEquals(listOf(home), read())
            assertEquals(listOf(local), read(timeline = "local"))
            assertEquals(listOf(other), read(account = "b"))
        }

    @Test
    fun `replacing a timeline drops its old posts and stores the cursor`() =
        runTest {
            val local = post(0, timeline = "local")
            dao.insertPosts(listOf(post(0), post(1), post(2), local))
            val fresh = post(0, postId = "new")
            dao.replace(listOf(fresh), cursor())
            assertEquals(listOf(fresh), read())
            assertEquals(cursor(), dao.cursor("a", "home"))
            assertEquals(listOf(local), read(timeline = "local"))
        }

    @Test
    fun `appending keeps the newer posts`() =
        runTest {
            dao.replace(listOf(post(0), post(1)), cursor(nextPosition = 2))
            val older = cursor(next = null, nextPosition = 4)
            dao.append(listOf(post(2), post(3)), older)
            assertEquals(listOf(post(0), post(1), post(2), post(3)), read())
            assertEquals(older, dao.cursor("a", "home"))
        }

    @Test
    fun `an older copy of a post is replaced`() =
        runTest {
            dao.insertPosts(listOf(post(0, payload = "first")))
            dao.insertPosts(listOf(post(0, payload = "second")))
            assertEquals(listOf(post(0, payload = "second")), read())
        }

    @Test
    fun `a deleted post leaves every timeline of the account`() =
        runTest {
            val other = post(0, account = "b", postId = "9")
            dao.insertPosts(listOf(post(0, postId = "9"), post(0, timeline = "local", postId = "9"), other))
            dao.deletePost("a", "9")
            assertEquals(emptyList(), read())
            assertEquals(emptyList(), read(timeline = "local"))
            assertEquals(listOf(other), read(account = "b"))
        }

    @Test
    fun `forgetting an account clears its posts and cursors`() =
        runTest {
            val other = post(0, account = "b")
            dao.insertPosts(listOf(post(0), post(0, timeline = "local"), other))
            dao.saveCursor(cursor())
            dao.saveCursor(cursor(account = "b"))
            dao.clearAccountPosts("a")
            dao.clearAccountCursors("a")
            assertEquals(emptyList(), read())
            assertEquals(emptyList(), read(timeline = "local"))
            assertNull(dao.cursor("a", "home"))
            assertEquals(listOf(other), read(account = "b"))
            assertEquals(cursor(account = "b"), dao.cursor("b", "home"))
        }

    @Test
    fun `a timeline without a cursor answers null`() =
        runTest {
            assertNull(dao.cursor("a", "home"))
        }
}
