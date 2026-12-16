package zone.thewired.droid.shell

import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "AccountEmojis"

/** The most pages of remote emoji loaded per account: 10 pages of 200. */
private const val MAX_REMOTE_PAGES = 10

/** Loads the custom emoji an account can pick from, for the shell. */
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

        /**
         * The custom emoji of other instances that [key]'s server knows, newest first, at most [MAX_REMOTE_PAGES]
         * pages; empty when there is no session, the server keeps no such list, or the first page fails.
         */
        suspend fun loadRemote(key: AccountKey): List<CustomEmoji> {
            val session = sessions.session(key)?.takeIf { it.capabilities.has(Capability.RemoteEmojis) }
            if (session == null) {
                breadcrumb("remote emoji not loaded: no session or no list for ${key.server.origin}")
                return emptyList()
            }
            breadcrumb("remote emoji load requested for ${key.server.origin}")
            val found = remotePages(session = session, cursor = null, pagesLeft = MAX_REMOTE_PAGES, found = emptyList())
            breadcrumb("remote emoji load: ${found.size} for ${key.server.origin}")
            return found
        }

        /** [found] plus the remote emoji from [cursor] on, following at most [pagesLeft] pages; stops at a failure. */
        private tailrec suspend fun remotePages(
            session: AccountSession,
            cursor: Cursor?,
            pagesLeft: Int,
            found: List<CustomEmoji>,
        ): List<CustomEmoji> {
            val outcome = session.emojis.remoteEmojis(cursor)
            if (outcome is Outcome.Failure) breadcrumb("remote emoji page failed: ${outcome.error}")
            val page = (outcome as? Outcome.Success)?.value ?: return found
            val all = found + page.items
            val next = page.next
            return if (next == null || pagesLeft <= 1) {
                all
            } else {
                remotePages(session = session, cursor = next, pagesLeft = pagesLeft - 1, found = all)
            }
        }

        /** Writes one step to the log. */
        private fun breadcrumb(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
