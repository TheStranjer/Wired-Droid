package zone.thewired.droid.core.database

import android.content.Context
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

/** Tests the queries over the seen posts. */
@RunWith(AndroidJUnit4::class)
class SeenPostDaoTest {
    /** Explains a failure. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** An in-memory database. */
    private lateinit var database: WiredDatabase

    /** The DAO under test. */
    private lateinit var dao: SeenPostDao

    /** Opens an empty database. */
    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WiredDatabase::class.java).build()
        dao = database.seenPostDao()
    }

    /** Closes the database. */
    @After
    fun close() {
        database.close()
    }

    /** Every post [account] saw. */
    private suspend fun read(account: String = "a"): List<SeenPostEntity> = dao.seenSince(account, 0)

    /** Records that [account] had the post [postId] in view for a millisecond at [nowMillis]. */
    private suspend fun glance(
        postId: String,
        nowMillis: Long,
        account: String = "a",
    ) {
        dao.record(account = account, postId = postId, nowMillis = nowMillis, dwellMillis = 1)
    }

    @Test
    fun `recording a post twice adds the dwell and keeps the first time`() =
        runTest {
            dao.record(account = "a", postId = "1", nowMillis = 10, dwellMillis = 100)
            dao.record(account = "a", postId = "1", nowMillis = 20, dwellMillis = 50)

            val row = SeenPostEntity(account = "a", postId = "1", firstSeenAtMillis = 10, dwellMillis = 150)
            assertEquals(listOf(row), read())
        }

    @Test
    fun `each account and post has its own row`() =
        runTest {
            dao.record(account = "a", postId = "1", nowMillis = 10, dwellMillis = 100)
            dao.record(account = "b", postId = "1", nowMillis = 20, dwellMillis = 50)
            dao.record(account = "a", postId = "2", nowMillis = 30, dwellMillis = 25)

            val first = SeenPostEntity(account = "a", postId = "1", firstSeenAtMillis = 10, dwellMillis = 100)
            val second = SeenPostEntity(account = "a", postId = "2", firstSeenAtMillis = 30, dwellMillis = 25)
            val other = SeenPostEntity(account = "b", postId = "1", firstSeenAtMillis = 20, dwellMillis = 50)
            assertEquals(listOf(first, second), read())
            assertEquals(listOf(other), read("b"))
        }

    @Test
    fun `seen since a time comes oldest first, from that account only`() =
        runTest {
            glance("3", 30)
            glance("1", 10)
            glance("2", 20)
            glance("4", 40, account = "b")

            assertEquals(listOf("2", "3"), dao.seenSince("a", 20).map { it.postId })
        }

    @Test
    fun `pruning drops posts first seen before the cut`() =
        runTest {
            glance("1", 10)
            glance("2", 20)
            glance("1", 10, account = "b")

            assertEquals(2, dao.pruneBefore(20))
            assertEquals(listOf("2"), read().map { it.postId })
            assertEquals(emptyList(), read("b"))
        }

    @Test
    fun `deleting an account drops only its rows`() =
        runTest {
            glance("1", 10)
            glance("2", 20)
            glance("1", 10, account = "b")

            assertEquals(2, dao.deleteAccount("a"))
            assertEquals(emptyList(), read())
            assertEquals(listOf("1"), read("b").map { it.postId })
        }
}
