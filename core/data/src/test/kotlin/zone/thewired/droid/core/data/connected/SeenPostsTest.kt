package zone.thewired.droid.core.data.connected

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.database.WiredDatabase
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Tests what the phone remembers of the posts seen, against a clock the test moves. */
@RunWith(AndroidJUnit4::class)
class SeenPostsTest {
    /** Explains a failure. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** What the clock reads. */
    private var time = Instant.fromEpochMilliseconds(100.days.inWholeMilliseconds)

    /** The account that sees the posts. */
    private val account = AccountKey(ProtocolId("proto"), ServerAddress("example.social"), "1")

    /** Another account on the same server. */
    private val other = AccountKey(ProtocolId("proto"), ServerAddress("example.social"), "2")

    /** An in-memory database. */
    private lateinit var database: WiredDatabase

    /** What is under test. */
    private lateinit var seen: SeenPosts

    /** Opens an empty database. */
    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WiredDatabase::class.java).build()
        val clock =
            object : Clock {
                /** The test's time. */
                override fun now(): Instant = time
            }
        seen = SeenPosts(dao = database.seenPostDao(), clock = clock, log = diagnostics.log)
    }

    /** Closes the database. */
    @After
    fun close() {
        database.close()
    }

    /** Lets [duration] go by. */
    private fun pass(duration: Duration) {
        time += duration
    }

    @Test
    fun `a post seen again keeps when it was first seen and adds the dwell`() =
        runTest {
            val first = time
            seen.record(account, listOf("a" to 2000L, "b" to 500L))
            pass(1.hours)
            seen.record(account, listOf("a" to 1000L))

            val expected = mapOf("a" to SeenPost(first, 3.seconds), "b" to SeenPost(first, 0.5.seconds))
            assertEquals(expected, seen.since(account, 24.hours))
            assertEquals(emptyMap(), seen.since(other, 24.hours))
        }

    @Test
    fun `posts first seen before the asked age are left out`() =
        runTest {
            seen.record(account, listOf("old" to 1000L))
            pass(25.hours)
            val recent = time
            seen.record(account, listOf("new" to 1000L))

            assertEquals(mapOf("new" to SeenPost(recent, 1.seconds)), seen.since(account, 24.hours))
        }

    @Test
    fun `recording forgets posts more than a week old`() =
        runTest {
            seen.record(account, listOf("eight days" to 1000L))
            pass(2.days)
            seen.record(other, listOf("six days" to 1000L))
            pass(6.days)
            seen.record(account, listOf("now" to 1000L))

            assertEquals(setOf("now"), seen.since(account, 30.days).keys)
            assertEquals(setOf("six days"), seen.since(other, 30.days).keys)
        }
}
