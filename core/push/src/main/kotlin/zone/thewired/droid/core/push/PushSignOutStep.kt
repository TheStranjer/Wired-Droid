package zone.thewired.droid.core.push

import zone.thewired.droid.core.data.signout.SignOutStep
import zone.thewired.droid.core.datastore.PushMarkStore
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "PushSignOutStep"

/** Ends an account's push subscription on its server and forgets what was shown, before the account signs out. */
public class PushSignOutStep
    @Inject
    constructor(
        /** The last notification shown per account. */
        private val marks: PushMarkStore,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) : SignOutStep {
        override suspend fun beforeSignOut(
            account: AccountKey,
            session: AccountSession?,
        ) {
            val outcome = session?.run { push.unsubscribe() }
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = "unsubscribed: ${outcome is Outcome.Success}")
            marks.forget(account.storageKey)
        }
    }
