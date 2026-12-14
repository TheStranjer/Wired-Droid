package zone.thewired.droid.core.database.learning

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

/** Tests the queries over the stored impressions. */
@RunWith(AndroidJUnit4::class)
class DeviceImpressionDaoTest {
    /** Explains a failure. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** An in-memory learning database. */
    private lateinit var database: DeviceLearningDatabase

    /** The DAO under test. */
    private lateinit var dao: DeviceImpressionDao

    /** Opens an empty database. */
    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DeviceLearningDatabase::class.java).build()
        dao = database.deviceImpressionDao()
    }

    /** Closes the database. */
    @After
    fun close() {
        database.close()
    }

    /** An impression of [postId] served to [account] at [servedAtMillis]. */
    private fun row(
        servedAtMillis: Long,
        account: String = "a",
        postId: String = "1",
        serverScore: Double = 0.5,
    ) = DeviceImpressionEntity(
        account = account,
        postId = postId,
        servedAtMillis = servedAtMillis,
        features = "[0.0]",
        schema = 1,
        serverScore = serverScore,
        isExploration = false,
    )

    /** Every stored impression of [account]. */
    private suspend fun read(account: String = "a"): List<DeviceImpressionEntity> = dao.rowsSince(account, 0)

    @Test
    fun `keeps served candidates per account`() =
        runTest {
            val other = row(1, account = "b")
            dao.insertServed(listOf(row(1), other))
            assertEquals(listOf(row(1)), read())
            assertEquals(listOf(other), read("b"))
        }

    @Test
    fun `serving the same post at the same time twice keeps the first`() =
        runTest {
            dao.insertServed(listOf(row(1, serverScore = 0.1)))
            dao.insertServed(listOf(row(1, serverScore = 0.9)))
            assertEquals(listOf(row(1, serverScore = 0.1)), read())
        }

    @Test
    fun `dwell adds up on the latest serving of a post`() =
        runTest {
            val otherPost = row(3, postId = "2")
            val otherAccount = row(4, account = "b")
            dao.insertServed(listOf(row(1), row(2), otherPost, otherAccount))
            assertEquals(1, dao.addDwell("a", "1", 100))
            assertEquals(1, dao.addDwell("a", "1", 50))
            assertEquals(listOf(row(1), row(2).copy(dwellMillis = 150), otherPost), read())
            assertEquals(listOf(otherAccount), read("b"))
        }

    @Test
    fun `engagement marks the latest serving of a post`() =
        runTest {
            val otherAccount = row(4, account = "b")
            dao.insertServed(listOf(row(1), row(2), otherAccount))
            assertEquals(1, dao.markEngaged("a", "1"))
            assertEquals(listOf(row(1), row(2).copy(isEngaged = true)), read())
            assertEquals(listOf(otherAccount), read("b"))
        }

    @Test
    fun `dwell for a post never served changes nothing`() =
        runTest {
            dao.insertServed(listOf(row(1)))
            assertEquals(0, dao.addDwell("a", "2", 100))
            assertEquals(0, dao.markEngaged("b", "1"))
            assertEquals(listOf(row(1)), read())
        }

    @Test
    fun `rows since a time come in serving order`() =
        runTest {
            dao.insertServed(listOf(row(3), row(1), row(2)))
            assertEquals(listOf(row(2), row(3)), dao.rowsSince("a", 2))
        }

    @Test
    fun `pruning drops rows served before the cut`() =
        runTest {
            dao.insertServed(listOf(row(1), row(2), row(1, account = "b")))
            assertEquals(2, dao.pruneBefore(2))
            assertEquals(listOf(row(2)), read())
            assertEquals(emptyList(), read("b"))
        }

    @Test
    fun `deleting an account drops only its rows`() =
        runTest {
            val other = row(1, account = "b")
            dao.insertServed(listOf(row(1), row(2), other))
            assertEquals(2, dao.deleteAccount("a"))
            assertEquals(emptyList(), read())
            assertEquals(listOf(other), read("b"))
        }
}
