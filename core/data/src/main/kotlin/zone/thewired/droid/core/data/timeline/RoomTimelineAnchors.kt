package zone.thewired.droid.core.data.timeline

import zone.thewired.droid.core.database.WiredDatabase
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import javax.inject.Inject

/** [TimelineAnchors] kept in the app's database, beside each saved timeline. */
internal class RoomTimelineAnchors
    @Inject
    constructor(
        /** The app's database. */
        private val database: WiredDatabase,
        /** Where each step is noted for failure reports. */
        private val log: LogSink,
    ) : TimelineAnchors {
        override suspend fun anchor(
            account: AccountKey,
            timeline: String,
        ): String? {
            val postKey = database.timelinePagingDao().anchor(account = account.storageKey, timeline = timeline)
            val state = if (postKey == null) "absent" else "present"
            log.noteCache("saved place of $timeline: $state")
            return postKey
        }

        override suspend fun saveAnchor(
            account: AccountKey,
            timeline: String,
            postKey: String?,
        ) {
            database
                .timelinePagingDao()
                .saveAnchor(account = account.storageKey, timeline = timeline, postKey = postKey)
            val place = if (postKey == null) "top" else "a post"
            log.noteCache("saved place of $timeline: $place")
        }
    }
