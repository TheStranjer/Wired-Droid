package zone.thewired.droid.core.data.timeline

import android.content.Context
import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingConfig
import androidx.paging.PagingState
import androidx.paging.RemoteMediator.InitializeAction
import androidx.paging.RemoteMediator.MediatorResult
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.database.PostCodec
import zone.thewired.droid.core.database.TimelineCursorEntity
import zone.thewired.droid.core.database.TimelineDao
import zone.thewired.droid.core.database.TimelinePostEntity
import zone.thewired.droid.core.database.WiredDatabase
import zone.thewired.droid.core.model.Boost
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalPagingApi::class)
@RunWith(AndroidJUnit4::class)
class TimelineMediatorTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private lateinit var database: WiredDatabase
    private lateinit var dao: TimelineDao
    private val time = Instant.fromEpochSeconds(1_700_000_000)
    private val clock =
        object : Clock {
            override fun now(): Instant = time
        }
    private val asked = mutableListOf<Cursor?>()
    private val answers = ArrayDeque<Outcome<Page<Post>>>()
    private val fetch: suspend (Cursor?) -> Outcome<Page<Post>> = { cursor ->
        asked += cursor
        answers.removeFirst()
    }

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

    private fun mediator() =
        TimelineMediator(
            dao = dao,
            account = ACCOUNT,
            timeline = "home",
            clock = clock,
            fetch = fetch,
            log = diagnostics.log,
        )

    private suspend fun loadOf(loadType: LoadType): MediatorResult =
        mediator().load(
            loadType,
            PagingState(
                pages = emptyList(),
                anchorPosition = null,
                config = PagingConfig(pageSize = 20),
                leadingPlaceholderCount = 0,
            ),
        )

    private fun answer(
        vararg ids: String,
        next: String? = null,
    ) {
        answers.add(page(ids.map { SampleData.post(it) }, next))
    }

    private fun page(
        posts: List<Post>,
        next: String?,
    ): Outcome<Page<Post>> = Outcome.Success(Page(items = posts, next = next?.let { Cursor(it) }, previous = null))

    private suspend fun save(
        vararg ids: String,
        next: String? = "n1",
        nextPosition: Long = ids.size.toLong(),
        refreshedAtMillis: Long = 0,
    ) {
        val rows =
            ids.mapIndexed { index, id ->
                TimelinePostEntity(
                    account = ACCOUNT,
                    timeline = "home",
                    postId = id,
                    position = index.toLong(),
                    payload = PostCodec.encode(SampleData.post(id)),
                )
            }
        dao.replace(rows, homeCursor(next, nextPosition, refreshedAtMillis))
    }

    private suspend fun rows(): List<TimelinePostEntity> =
        dao.posts(account = ACCOUNT, timeline = "home", limit = 10, offset = 0)

    private suspend fun places(): List<Pair<String, Long>> = rows().map { it.postId to it.position }

    private suspend fun cursor(): TimelineCursorEntity? = dao.cursor(ACCOUNT, "home")

    private fun homeCursor(
        next: String?,
        nextPosition: Long,
        refreshedAtMillis: Long = time.toEpochMilliseconds(),
    ) = TimelineCursorEntity(
        account = ACCOUNT,
        timeline = "home",
        next = next,
        nextPosition = nextPosition,
        refreshedAtMillis = refreshedAtMillis,
    )

    private fun MediatorResult.isEnd(): Boolean {
        check(this is MediatorResult.Success)
        return endOfPaginationReached
    }

    private fun MediatorResult.sessionError(): SessionError {
        check(this is MediatorResult.Error)
        val thrown = throwable
        check(thrown is SessionErrorException)
        return thrown.error
    }

    @Test
    fun `asks for a refresh when nothing is saved`() =
        runTest {
            assertEquals(InitializeAction.LAUNCH_INITIAL_REFRESH, mediator().initialize())
        }

    @Test
    fun `skips the refresh when the saved timeline is fresh`() =
        runTest {
            save("a", refreshedAtMillis = (time - 4.minutes).toEpochMilliseconds())
            assertEquals(InitializeAction.SKIP_INITIAL_REFRESH, mediator().initialize())
            save("a", refreshedAtMillis = (time - 6.minutes).toEpochMilliseconds())
            assertEquals(InitializeAction.LAUNCH_INITIAL_REFRESH, mediator().initialize())
        }

    @Test
    fun `a first refresh saves the newest page`() =
        runTest {
            answer("a", "b", "c", next = "n1")
            assertFalse(loadOf(LoadType.REFRESH).isEnd())
            assertEquals(listOf("a" to 0L, "b" to 1L, "c" to 2L), places())
            assertEquals(
                listOf("a", "b", "c").map { SampleData.post(it) },
                rows().map { PostCodec.decode(it.payload) },
            )
            assertEquals(homeCursor(next = "n1", nextPosition = 3), cursor())
            assertEquals(listOf<Cursor?>(null), asked)
        }

    @Test
    fun `a refresh that reaches the saved posts adds only the newer ones`() =
        runTest {
            save("c", "d")
            answer("a", "b", "c", next = "other")
            assertFalse(loadOf(LoadType.REFRESH).isEnd())
            assertEquals(listOf("a" to -2L, "b" to -1L, "c" to 0L, "d" to 1L), places())
            assertEquals(homeCursor(next = "n1", nextPosition = 2), cursor())
        }

    @Test
    fun `a refresh after a gap replaces the saved timeline`() =
        runTest {
            save("x", "y")
            answer("a", "b")
            assertTrue(loadOf(LoadType.REFRESH).isEnd())
            assertEquals(listOf("a" to 0L, "b" to 1L), places())
            assertEquals(homeCursor(next = null, nextPosition = 2), cursor())
        }

    @Test
    fun `a boost and its post are kept apart`() =
        runTest {
            val post = SampleData.post("p")
            val boost = Boost(id = "b1", by = SampleData.author("2"), createdAt = time)
            answers.add(page(listOf(post.copy(boost = boost), post), next = null))
            assertTrue(loadOf(LoadType.REFRESH).isEnd())
            assertEquals(listOf("b1" to 0L, "p" to 1L), places())
        }

    @Test
    fun `an older page is saved after the others`() =
        runTest {
            save("a", "b", "c")
            answer("d", "e")
            assertTrue(loadOf(LoadType.APPEND).isEnd())
            assertEquals(listOf("a" to 0L, "b" to 1L, "c" to 2L, "d" to 3L, "e" to 4L), places())
            assertEquals(homeCursor(next = null, nextPosition = 5, refreshedAtMillis = 0), cursor())
            assertEquals(listOf<Cursor?>(Cursor("n1")), asked)
        }

    @Test
    fun `nothing older is fetched at the end`() =
        runTest {
            assertTrue(loadOf(LoadType.APPEND).isEnd())
            assertNull(cursor())
            save("a", next = null)
            assertTrue(loadOf(LoadType.APPEND).isEnd())
            assertEquals(emptyList(), asked)
        }

    @Test
    fun `prepending is never needed`() =
        runTest {
            assertTrue(loadOf(LoadType.PREPEND).isEnd())
            assertEquals(emptyList(), asked)
        }

    @Test
    fun `a failed load keeps what is saved and reports the session error`() =
        runTest {
            save("a", "b")
            val before = rows()
            answers.add(Outcome.Failure(SessionError.NotFound))
            answers.add(Outcome.Failure(SessionError.NotFound))
            assertEquals(SessionError.NotFound, loadOf(LoadType.REFRESH).sessionError())
            assertEquals(SessionError.NotFound, loadOf(LoadType.APPEND).sessionError())
            assertEquals(before, rows())
            assertEquals(homeCursor(next = "n1", nextPosition = 2, refreshedAtMillis = 0), cursor())
        }

    @Test
    fun `leaves breadcrumbs`() =
        runTest {
            answer("a", "b", "c", next = "n1")
            assertEquals(InitializeAction.LAUNCH_INITIAL_REFRESH, mediator().initialize())
            assertFalse(loadOf(LoadType.REFRESH).isEnd())
            val messages = diagnostics.log.entries.map { it.message }
            assertTrue("cache is stale or empty" in messages)
            assertTrue("refresh replaced the cache: 3 posts, next cursor present" in messages)
        }

    private companion object {
        const val ACCOUNT = "account"
    }
}
