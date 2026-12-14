package zone.thewired.droid

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import zone.thewired.droid.core.data.connected.SeenPosts
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.ranking.DeviceConnectedFeed
import zone.thewired.droid.core.data.timeline.DefaultTimeline
import zone.thewired.droid.core.data.timeline.DefaultTimelines
import zone.thewired.droid.core.data.timeline.HandledMarkers
import zone.thewired.droid.core.data.timeline.TimelineAnchors
import zone.thewired.droid.core.data.timeline.TimelineCache
import zone.thewired.droid.core.database.SeenPostDao
import zone.thewired.droid.core.database.SeenPostEntity
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import kotlin.time.Clock

/** Fakes of what the timeline reads, kept apart from [TestDoubles] to keep that file short. */
internal object TimelineTestDoubles {
    /** Default timelines kept in memory: every account opens on [choice]. */
    class FakeDefaultTimelines(
        var choice: DefaultTimeline = DefaultTimeline.Home,
    ) : DefaultTimelines {
        override fun observe(account: AccountKey): Flow<DefaultTimeline> = flowOf(choice)

        override suspend fun sync(account: AccountKey) = Unit

        override suspend fun set(
            account: AccountKey,
            choice: DefaultTimeline,
        ) {
            this.choice = choice
        }
    }

    /** A timeline cache that saves nothing: it pages straight from the server and records what it was told. */
    class PassThroughTimelineCache : TimelineCache {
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

    /** A device-ranked feed with no model and nowhere to keep impressions; no test here ranks on the phone. */
    fun deviceFeed(): DeviceConnectedFeed =
        DeviceConnectedFeed(
            models = TrainerTestDoubles.NoModels(),
            impressions = TrainerTestDoubles.CountingImpressions(),
            seen = seenPosts(),
            clock = Clock.System,
            log = LogSink { _, _, _ -> },
        )

    /** A memory of seen posts with nowhere to keep them; no test here reads them. */
    fun seenPosts(): SeenPosts = SeenPosts(dao = ForgetfulSeenPosts(), clock = Clock.System, log = { _, _, _ -> })

    /** Seen posts that are never stored. */
    private class ForgetfulSeenPosts : SeenPostDao {
        override suspend fun addDwell(
            account: String,
            postId: String,
            dwellMillis: Long,
        ): Int = 0

        override suspend fun insert(row: SeenPostEntity) = Unit

        override suspend fun seenSince(
            account: String,
            sinceMillis: Long,
        ): List<SeenPostEntity> = emptyList()

        override suspend fun pruneBefore(beforeMillis: Long): Int = 0

        override suspend fun deleteAccount(account: String): Int = 0
    }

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

    /** Timeline anchors that answer [saved], none unless set, and record what they were asked. */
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
        }
    }
}
