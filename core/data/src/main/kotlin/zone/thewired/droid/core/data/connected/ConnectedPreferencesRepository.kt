package zone.thewired.droid.core.data.connected

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedPreferencesChange
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import javax.inject.Inject
import javax.inject.Singleton

/** The name this class writes its log lines under. */
private const val LOG_TAG = "ConnectedPreferences"

/** What a breadcrumb says of a preference the change leaves as it is. */
private const val UNCHANGED = "unchanged"

/**
 * Every signed-in account's Connected preferences, as last read from or saved to its server, and whether the
 * reader put off choosing a consent. One instance serves the whole app; kept in memory, read again on demand.
 */
@Singleton
public class ConnectedPreferencesRepository
    @Inject
    constructor(
        /** Finds each account's session. */
        private val sessions: SessionProvider,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** The preferences known so far, by account. */
        private val known = MutableStateFlow<Map<AccountKey, ConnectedPreferences>>(emptyMap())

        /** The accounts whose reader put off the consent question since the app started. */
        private val postponed = MutableStateFlow<Set<AccountKey>>(emptySet())

        /** The preferences of [account] as they change; null until they were read. */
        public fun preferences(account: AccountKey): Flow<ConnectedPreferences?> =
            known.map { it[account] }.distinctUntilChanged()

        /** The preferences of [account] known right now, or null. */
        public fun cached(account: AccountKey): ConnectedPreferences? = known.value[account]

        /** Whether the reader of [account] put off the consent question, as it changes. */
        public fun isPostponed(account: AccountKey): Flow<Boolean> =
            postponed.map { account in it }.distinctUntilChanged()

        /** Reads the preferences of [account] from its server and keeps them; a failure keeps what was known. */
        public suspend fun refresh(account: AccountKey): Outcome<ConnectedPreferences> {
            debug("refresh requested: ${account.server.origin}")
            val session = sessions.session(account) ?: return signedOut()
            return session.discovery.connectedPreferences().also { keep(account, it, step = "refresh") }
        }

        /** Saves [change] for [account] and keeps what the server answered. */
        public suspend fun save(
            account: AccountKey,
            change: ConnectedPreferencesChange,
        ): Outcome<ConnectedPreferences> {
            val consent = change.consent ?: UNCHANGED
            val filter = change.isLanguageFilterOn ?: UNCHANGED
            val count = change.languages?.size ?: UNCHANGED
            debug("save requested: consent $consent, filter $filter, languages $count")
            val session = sessions.session(account) ?: return signedOut()
            return session.discovery.saveConnectedPreferences(change).also { keep(account, it, step = "save") }
        }

        /** Puts off the consent question for [account] until the app restarts. */
        public fun postpone(account: AccountKey) {
            postponed.update { it + account }
            debug("consent postponed")
        }

        /** Keeps the preferences [step] answered for [account]; a failure keeps what was known. */
        private fun keep(
            account: AccountKey,
            outcome: Outcome<ConnectedPreferences>,
            step: String,
        ) {
            when (outcome) {
                is Outcome.Success -> {
                    known.update { it + (account to outcome.value) }
                    debug("$step arrived: consent ${outcome.value.consent ?: "unchosen"}")
                }

                is Outcome.Failure -> {
                    debug("$step failed: ${outcome.error}")
                }
            }
        }

        /** The answer for an account that has no session. */
        private fun signedOut(): Outcome.Failure {
            debug("no session")
            return Outcome.Failure(SessionError.Unauthorized)
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
