package zone.thewired.droid.core.data.ranking

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.data.connected.READ_DWELL
import zone.thewired.droid.core.data.connected.SeenPosts
import zone.thewired.droid.core.data.ranking.RankingDoubles.MemoryModels
import zone.thewired.droid.core.database.WiredDatabase
import zone.thewired.droid.core.database.learning.DeviceImpressionEntity
import zone.thewired.droid.core.database.learning.DeviceLearningDatabase
import zone.thewired.droid.core.database.learning.encodeFeatures
import zone.thewired.droid.core.model.ConnectedReason
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.CandidateBatch
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.RankingCandidate
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ranking.FeatureSchema
import zone.thewired.droid.core.ranking.PersonalModel
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Tests what [DeviceConnectedFeed] ranks, serves and records. */
@RunWith(AndroidJUnit4::class)
class DeviceConnectedFeedTest {
    /** Prints the breadcrumbs of a failed test. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The reader's account. */
    private val key = SampleData.accountKey()

    /** The session of the account. */
    private val session = FakeAccountSession(key)

    /** The trained models. */
    private val models = MemoryModels()

    /** The time the feed reads. */
    private val clock = TestClock()

    /** An in-memory learning database. */
    private lateinit var database: DeviceLearningDatabase

    /** An in-memory database that remembers the posts seen. */
    private lateinit var cache: WiredDatabase

    /** What the reader has seen. */
    private lateinit var seen: SeenPosts

    /** Opens empty databases and lets the server have every post asked for. */
    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DeviceLearningDatabase::class.java).build()
        cache = Room.inMemoryDatabaseBuilder(context, WiredDatabase::class.java).build()
        seen = SeenPosts(dao = cache.seenPostDao(), clock = clock, log = diagnostics.log)
        session.timelines.posts = { ids -> Outcome.Success(ids.map { SampleData.post(it) }) }
    }

    /** Closes the databases. */
    @After
    fun close() {
        database.close()
        cache.close()
    }

    @Test
    fun `a seen post the model ranks first comes last, and a read one is left out`() =
        runTest {
            models.saved[key] = followedModel()
            val followed = listOf(candidate("2", isFollowed = true), candidate("4", isFollowed = true))
            offer(batch(listOf(candidate("1"), candidate("3")) + followed))
            seen.record(account = key, seen = listOf("2" to 1000L, "4" to READ_DWELL.inWholeMilliseconds))

            val page = load(feed())

            assertEquals(listOf("1", "3", "2"), page.items.map { it.id })
        }

    @Test
    fun `a post the reader acted on is left out and not recorded as served`() =
        runTest {
            offer(batch(listOf(candidate("p1"), candidate("p2"))))
            session.timelines.posts = { ids ->
                Outcome.Success(ids.map { SampleData.post(it).copy(isBookmarked = it == "p1") })
            }

            val page = load(feed())

            assertEquals(listOf("p2"), page.items.map { it.id })
            assertEquals(listOf("p2"), rows().map { it.postId })
        }

    @Test
    fun `a refresh ranks the batch with the reader's model`() =
        runTest {
            models.saved[key] = followedModel()
            offer(batch(listOf(candidate("1"), candidate("2", isFollowed = true))))

            val page = load(feed())

            assertEquals(listOf("connectedCandidates 500"), session.discovery.calls)
            assertEquals(listOf("posts 2,1"), session.timelines.calls)
            assertEquals(listOf("2", "1"), page.items.map { it.id })
        }

    @Test
    fun `without a model the server's order stands`() =
        runTest {
            offer(batch(listOf(candidate("1"), candidate("2", isFollowed = true))))

            val _ = load(feed())

            assertEquals(listOf("posts 1,2"), session.timelines.calls)
        }

    @Test
    fun `exploration candidates keep their place`() =
        runTest {
            models.saved[key] = followedModel()
            val explored = candidate("2").copy(isExploration = true)
            offer(batch(listOf(candidate("1"), explored, candidate("3", isFollowed = true))))

            val _ = load(feed())

            assertEquals(listOf("posts 3,2,1"), session.timelines.calls)
        }

    @Test
    fun `a batch of another schema keeps the server's order`() =
        runTest {
            models.saved[key] = followedModel()
            val candidates = listOf(candidate("1"), candidate("2", isFollowed = true))
            offer(batch(candidates).copy(schema = 2))

            val _ = load(feed())

            assertEquals(listOf("posts 1,2"), session.timelines.calls)
            assertEquals(listOf(2, 2), rows().map { it.schema })
        }

    @Test
    fun `pages walk the ranking twenty at a time`() =
        runTest {
            val ids = List(45) { "$it" }
            offer(batch(ids.map { candidate(it) }))
            val feed = feed()

            val first = load(feed)
            val second = load(feed, first.next)
            val third = load(feed, second.next)

            assertEquals(ids, (first.items + second.items + third.items).map { it.id })
            assertEquals(listOf(20, 20, 5), listOf(first, second, third).map { it.items.size })
            assertEquals(
                ids.chunked(20).map { "posts ${it.joinToString(",")}" },
                session.timelines.calls,
            )
            assertNull(third.next)
            assertNull(first.previous)
            assertEquals(1, session.discovery.calls.size)
        }

    @Test
    fun `a cursor past the batch ends the list`() =
        runTest {
            offer(batch(listOf(candidate("1"))))
            val feed = feed()
            val _ = load(feed)

            val page = load(feed, Cursor("${clock.now.toEpochMilliseconds()}:20"))

            assertEquals(END, page)
            assertEquals(listOf("posts 1"), session.timelines.calls)
        }

    @Test
    fun `posts carry the reasons the server gave`() =
        runTest {
            val reasons = listOf(ConnectedReason.Followed, ConnectedReason.SocialProof(count = 2))
            offer(batch(listOf(candidate("1").copy(reasons = reasons), candidate("2"))))

            val page = load(feed())

            assertEquals(listOf(reasons, emptyList()), page.items.map { it.connectedReasons })
        }

    @Test
    fun `posts the server no longer has are not recorded`() =
        runTest {
            offer(batch(listOf(candidate("1"), candidate("2"))))
            session.timelines.posts = { Outcome.Success(listOf(SampleData.post("2"))) }

            val page = load(feed())

            assertEquals(listOf("2"), page.items.map { it.id })
            assertEquals(listOf("2"), rows().map { it.postId })
        }

    @Test
    fun `each post handed out is recorded with its features`() =
        runTest {
            val explored = candidate("1", isFollowed = true).copy(serverScore = 0.75, isExploration = true)
            offer(batch(listOf(explored)))

            val _ = load(feed())

            val expected =
                DeviceImpressionEntity(
                    account = key.storageKey,
                    postId = "1",
                    servedAtMillis = clock.now.toEpochMilliseconds(),
                    features = encodeFeatures(explored.features),
                    schema = FeatureSchema.VERSION,
                    serverScore = 0.75,
                    isExploration = true,
                )
            assertEquals(listOf(expected), rows())
        }

    @Test
    fun `dwell is added to the served post`() =
        runTest {
            offer(batch(listOf(candidate("1"), candidate("2"))))
            val feed = feed()
            val _ = load(feed)

            feed.recordDwell(account = key, postId = "1", millis = 2000)
            feed.recordDwell(account = key, postId = "1", millis = 500)

            assertEquals(listOf(2500L, 0L), rows().map { it.dwellMillis })
        }

    @Test
    fun `engagement marks the served post`() =
        runTest {
            offer(batch(listOf(candidate("1"), candidate("2"))))
            val feed = feed()
            val _ = load(feed)

            feed.markEngaged(account = key, postId = "2")

            assertEquals(listOf(false, true), rows().map { it.isEngaged })
        }

    @Test
    fun `a cursor from an older batch ends the list`() =
        runTest {
            offer(batch(List(25) { candidate("$it") }))
            val feed = feed()
            val old = load(feed).next
            clock.now += 1.seconds
            val _ = load(feed)

            val page = load(feed, old)

            assertEquals(END, page)
            assertEquals(2, session.timelines.calls.size)
        }

    @Test
    fun `a malformed cursor ends the list`() =
        runTest {
            offer(batch(listOf(candidate("1"))))
            val feed = feed()
            val _ = load(feed)
            val token = clock.now.toEpochMilliseconds()

            val pages = listOf("", "$token", "$token:x", "$token:-1").map { load(feed, Cursor(it)) }

            assertEquals(List(4) { END }, pages)
            assertEquals(listOf("posts 1"), session.timelines.calls)
        }

    @Test
    fun `a refused batch is a failure`() =
        runTest {
            session.discovery.connectedCandidates = { Outcome.Failure(SessionError.NotFound) }

            val outcome = feed().load(session = session, account = key, cursor = null)

            assertEquals(Outcome.Failure(SessionError.NotFound), outcome)
            assertEquals(emptyList(), session.timelines.calls)
        }

    @Test
    fun `a failed post fetch is a failure`() =
        runTest {
            offer(batch(listOf(candidate("1"))))
            session.timelines.posts = { Outcome.Failure(SessionError.NotFound) }

            val outcome = feed().load(session = session, account = key, cursor = null)

            assertEquals(Outcome.Failure(SessionError.NotFound), outcome)
            assertEquals(emptyList(), rows())
        }

    @Test
    fun `an empty batch is an empty list`() =
        runTest {
            offer(batch(emptyList()))

            val page = load(feed())

            assertEquals(END, page)
            assertEquals(emptyList(), session.timelines.calls)
        }

    /** The feed under test. */
    private fun feed(): DeviceConnectedFeed =
        DeviceConnectedFeed(
            models = models,
            impressions = database.deviceImpressionDao(),
            seen = seen,
            clock = clock,
            log = diagnostics.log,
        )

    /** The page of [feed] at [cursor], which must load. */
    private suspend fun load(
        feed: DeviceConnectedFeed,
        cursor: Cursor? = null,
    ): Page<Post> {
        val outcome = feed.load(session = session, account = key, cursor = cursor)
        return assertIs<Outcome.Success<Page<Post>>>(outcome).value
    }

    /** Makes the server offer [batch]. */
    private fun offer(batch: CandidateBatch) {
        session.discovery.connectedCandidates = { Outcome.Success(batch) }
    }

    /** A batch of [candidates] in the schema the app understands. */
    private fun batch(candidates: List<RankingCandidate>): CandidateBatch =
        CandidateBatch(schema = FeatureSchema.VERSION, featureNames = FeatureSchema.NAMES, candidates = candidates)

    /** A candidate for the post [id] whose only feature set is `followed`, when [isFollowed]. */
    private fun candidate(
        id: String,
        isFollowed: Boolean = false,
    ): RankingCandidate =
        RankingCandidate(
            postId = id,
            features = FeatureSchema.NAMES.map { if (it == "followed" && isFollowed) 1.0 else 0.0 },
            serverScore = 0.5,
            isExploration = false,
            reasons = emptyList(),
        )

    /** A model that cares only whether the reader follows the author. */
    private fun followedModel(): PersonalModel =
        PersonalModel(
            schema = FeatureSchema.VERSION,
            weights = FeatureSchema.NAMES.map { if (it == "followed") 5.0 else 0.0 } + 0.0,
            bias = 0.0,
            trainedAtMillis = 0,
            rows = 300,
        )

    /** Every impression recorded for the account, by post id. */
    private suspend fun rows(): List<DeviceImpressionEntity> =
        database.deviceImpressionDao().rowsSince(key.storageKey, 0).sortedBy { it.postId }

    /** A clock that moves only when a test moves it. */
    private class TestClock : Clock {
        /** The time it shows. */
        var now: Instant = Instant.fromEpochSeconds(1_700_000_000)

        override fun now(): Instant = now
    }

    /** What the tests expect over and over. */
    private companion object {
        /** A page with nothing on it and nowhere to go from it. */
        val END = Page<Post>(items = emptyList(), next = null, previous = null)
    }
}
