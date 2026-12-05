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
class TimelinePagingDaoTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private lateinit var database: WiredDatabase
    private lateinit var dao: TimelineDao
    private lateinit var paging: TimelinePagingDao

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WiredDatabase::class.java).build()
        dao = database.timelineDao()
        paging = database.timelinePagingDao()
    }

    @After
    fun close() {
        database.close()
    }

    private fun post(
        position: Long,
        timeline: String = "home",
        postId: String = position.toString(),
    ) = TimelinePostEntity(
        account = "a",
        timeline = timeline,
        postId = postId,
        position = position,
        payload = "post $position",
    )

    private fun cursor(anchorKey: String? = null) =
        TimelineCursorEntity(
            account = "a",
            timeline = "home",
            next = "older",
            nextPosition = 2,
            refreshedAtMillis = 1_000,
            anchorKey = anchorKey,
        )

    @Test
    fun `pages the cached posts newest first`() =
        runTest {
            dao.insertPosts(listOf(post(2), post(0), post(1), post(0, timeline = "local")))
            val result =
                paging.pagingSource("a", "home").load(
                    PagingSource.LoadParams.Refresh(key = null, loadSize = 2, placeholdersEnabled = false),
                )
            check(result is PagingSource.LoadResult.Page)
            assertEquals(listOf(post(0), post(1)), result.data)
        }

    @Test
    fun `remembers and forgets the place`() =
        runTest {
            dao.saveCursor(cursor())
            paging.saveAnchor("a", "home", "p2")
            assertEquals("p2", paging.anchor("a", "home"))
            paging.saveAnchor("a", "home", null)
            assertNull(paging.anchor("a", "home"))
        }

    @Test
    fun `remembers nothing without a saved timeline`() =
        runTest {
            paging.saveAnchor("a", "home", "p2")
            assertNull(paging.anchor("a", "home"))
        }

    @Test
    fun `counts the posts above the remembered one`() =
        runTest {
            dao.insertPosts(
                listOf(
                    post(-2, postId = "n2"),
                    post(-1, postId = "n1"),
                    post(0, postId = "p0"),
                    post(1, postId = "p1"),
                    post(-3, timeline = "local", postId = "other"),
                ),
            )
            dao.saveCursor(cursor(anchorKey = "p0"))
            assertEquals(2, paging.anchorIndex("a", "home"))
        }

    @Test
    fun `counts nothing without a place or when its post is gone`() =
        runTest {
            dao.insertPosts(listOf(post(0), post(1)))
            dao.saveCursor(cursor())
            assertEquals(0, paging.anchorIndex("a", "home"))
            paging.saveAnchor("a", "home", "gone")
            assertEquals(0, paging.anchorIndex("a", "home"))
        }

    @Test
    fun `a joining copy keeps the place and a new cursor drops it`() =
        runTest {
            dao.saveCursor(cursor(anchorKey = "p0"))
            val saved = checkNotNull(dao.cursor("a", "home"))
            dao.saveCursor(saved.copy(refreshedAtMillis = 2_000))
            assertEquals("p0", paging.anchor("a", "home"))
            dao.saveCursor(cursor())
            assertNull(paging.anchor("a", "home"))
        }
}
