package zone.thewired.droid.core.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.UnauthorizedListener
import javax.inject.Inject
import javax.inject.Singleton

/** The name this class writes its log lines under. */
private const val LOG_TAG = "AccountAuthState"

/**
 * Which accounts must sign in again because their server refused their credentials. One instance serves the
 * whole app; protocols report refusals to it, and a completed sign-in of the account clears its flag.
 * Kept in memory: after a restart the next refused request flags the account again.
 */
@Singleton
public class AccountAuthState
    @Inject
    constructor(
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) : UnauthorizedListener {
        /** The writable [needsSignIn]. */
        private val flagged = MutableStateFlow<Set<AccountKey>>(emptySet())

        /** The accounts whose credentials were refused since they last signed in. */
        public val needsSignIn: StateFlow<Set<AccountKey>> = flagged.asStateFlow()

        /** Flags [account] as having to sign in again. */
        override fun onUnauthorized(account: AccountKey) {
            val before = flagged.getAndUpdate { it + account }
            if (account !in before) debug("needs sign-in: ${account.server.origin}")
        }

        /** Forgets that [account] must sign in again, for when it just did. */
        public fun clear(account: AccountKey) {
            val before = flagged.getAndUpdate { it - account }
            if (account in before) debug("signed in again: ${account.server.origin}")
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
