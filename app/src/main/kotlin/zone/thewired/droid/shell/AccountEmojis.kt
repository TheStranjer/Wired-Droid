package zone.thewired.droid.shell

import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.session.Outcome
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "AccountEmojis"

/** Loads the custom emoji of an account's server, for the shell. */
class AccountEmojis
    @Inject
    constructor(
        /** Opens the account's session. */
        private val sessions: SessionProvider,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** The custom emoji of [key]'s server, or an empty list when there is no session or the call fails. */
        suspend fun load(key: AccountKey): List<CustomEmoji> {
            val session = sessions.session(key)
            if (session == null) {
                breadcrumb("emoji load failed: no session for ${key.server.origin}")
                return emptyList()
            }
            return when (val outcome = session.emojis.customEmojis()) {
                is Outcome.Success -> {
                    breadcrumb("emoji load: ${outcome.value.size} for ${key.server.origin}")
                    outcome.value
                }

                is Outcome.Failure -> {
                    breadcrumb("emoji load failed: ${outcome.error}")
                    emptyList()
                }
            }
        }

        /** Writes one step to the log. */
        private fun breadcrumb(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
