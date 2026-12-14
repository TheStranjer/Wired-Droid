package zone.thewired.droid.feature.timeline

import androidx.paging.PagingData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.timeline.DefaultTimeline
import zone.thewired.droid.core.data.timeline.DefaultTimelines
import zone.thewired.droid.core.data.timeline.HandledMarkers
import zone.thewired.droid.core.data.timeline.HomeMarkerSync
import zone.thewired.droid.core.data.timeline.TimelineAnchors
import zone.thewired.droid.core.data.timeline.TimelineCache
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.SampleData
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** Posts and times for the timeline tests. */
internal object TimelineFixtures {
    /** The marker versions dealt with, kept in memory. */
    class MemoryHandledMarkers : HandledMarkers {
        /** The version noted for each account. */
        val versions: MutableMap<AccountKey, Long> = mutableMapOf()

        override suspend fun version(account: AccountKey): Long? = versions[account]

        override suspend fun save(
            account: AccountKey,
            version: Long,
        ) {
            versions[account] = version
        }
    }

    /** Default timelines kept in memory: every account opens on [choice]; records what was synced. */
    class FakeDefaultTimelines(
        var choice: DefaultTimeline = DefaultTimeline.Home,
    ) : DefaultTimelines {
        /** The accounts whose choice was asked to be read from the server, in order. */
        val syncs: MutableList<AccountKey> = mutableListOf()

        override fun observe(account: AccountKey): Flow<DefaultTimeline> = flowOf(choice)

        override suspend fun sync(account: AccountKey) {
            syncs += account
        }

        override suspend fun set(
            account: AccountKey,
            choice: DefaultTimeline,
        ) {
            this.choice = choice
        }
    }

    /** A clock that stands still until the test moves it. */
    class FakeClock : Clock {
        /** What the clock says. */
        private var time = Instant.fromEpochSeconds(0)

        /** The moment the test has moved to. */
        override fun now(): Instant = time

        /** Moves the clock on by [duration]. */
        fun advance(duration: Duration) {
            time += duration
        }
    }

    /** The moment the screens are drawn at, a day after the sample posts were written. */
    val now: Instant = Instant.fromEpochSeconds(1_700_086_400L)

    /** A [HomeMarkerSync] over [sessions] that notes the versions dealt with in [handled]. */
    fun markerSync(
        sessions: SessionProvider,
        scope: CoroutineScope,
        log: LogSink,
        handled: HandledMarkers = MemoryHandledMarkers(),
    ): HomeMarkerSync = HomeMarkerSync(sessions = sessions, scope = scope, log = log, handled = handled)

    /** A plain post with the server id [id] and [content], by an author without an avatar, without media or poll. */
    fun post(
        id: String = "1",
        content: String = "<p>Hello timeline $id</p>",
    ): Post {
        val sample = SampleData.post(id)
        return sample.copy(
            author = sample.author.copy(displayName = "Lain", avatarUrl = null, emojis = emptyList()),
            content = content,
            emojis = emptyList(),
            spoilerText = "",
            isSensitive = false,
            media = emptyList(),
            poll = null,
            reactions = emptyList(),
        )
    }

    /** A timeline cache that saves nothing: it pages straight from the server and records what it was told. */
    class RecordingTimelineCache : TimelineCache {
        /** What the cache was asked, in order. */
        val calls: MutableList<String> = mutableListOf()

        override fun pages(
            account: AccountKey,
            timeline: String,
            fetch: suspend (Cursor?) -> Outcome<Page<Post>>,
        ): Flow<PagingData<Post>> {
            calls += "pages ${account.storageKey} $timeline"
            return sessionPager(load = fetch).flow
        }

        override suspend fun forget(
            account: AccountKey,
            postKey: String,
        ) {
            calls += "forget ${account.storageKey} $postKey"
        }

        override suspend fun forgetAccount(account: AccountKey) {
            calls += "forgetAccount ${account.storageKey}"
        }
    }

    /** Timeline anchors kept in memory: they answer [saved] and record what they were asked. */
    class RecordingTimelineAnchors(
        var saved: String? = null,
    ) : TimelineAnchors {
        /** What the anchors were asked, in order. */
        val calls: MutableList<String> = mutableListOf()

        override suspend fun anchor(
            account: AccountKey,
            timeline: String,
        ): String? {
            calls += "anchor ${account.storageKey} $timeline"
            return saved
        }

        override suspend fun saveAnchor(
            account: AccountKey,
            timeline: String,
            postKey: String?,
        ) {
            calls += "save ${account.storageKey} $timeline ${postKey ?: "null"}"
            saved = postKey
        }
    }
}
