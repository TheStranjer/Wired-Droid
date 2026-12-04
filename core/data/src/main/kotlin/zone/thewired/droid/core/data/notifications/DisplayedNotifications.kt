package zone.thewired.droid.core.data.notifications

import zone.thewired.droid.core.datastore.DisplayedNotificationStore
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

/** The name this class writes its log lines under. */
private const val LOG_TAG = "DisplayedNotifications"

/**
 * The notifications already displayed on this phone, per account, so none is displayed twice. One instance
 * serves the app.
 */
@Singleton
public class DisplayedNotifications
    @Inject
    constructor(
        /** Where the ids are kept. */
        private val store: DisplayedNotificationStore,
        /** Tells when an id was added. */
        private val clock: Clock,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** The ids of [account]'s notifications displayed so far. */
        public suspend fun displayed(account: AccountKey): Set<String> = store.displayed(account.storageKey).keys

        /** Remembers that [ids] of [account] were displayed now. */
        public suspend fun record(
            account: AccountKey,
            ids: Collection<String>,
        ) {
            if (ids.isEmpty()) return
            store.add(account = account.storageKey, ids = ids, at = clock.now())
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = "recorded ${ids.size} displayed")
        }
    }
