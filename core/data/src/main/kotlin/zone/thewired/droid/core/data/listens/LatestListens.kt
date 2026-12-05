package zone.thewired.droid.core.data.listens

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The name this class writes its log lines under. */
private const val LOG_TAG = "LatestListens"

/** How long a listen that was found stays fresh. */
private val FRESH_AFTER_HIT = 60.seconds

/** How long an answer without any listen stays fresh. */
private val FRESH_AFTER_EMPTY = 10.minutes

/** How long an author is left alone after a failed request. */
private val BACKOFF_AFTER_FAILURE = 5.minutes

/** How many requests may be out at once, so a long thread does not fire dozens together. */
private const val MAX_PARALLEL_REQUESTS = 4

/**
 * The latest listen of each post author, per account, fetched on demand and kept for a while. One instance
 * serves the whole app.
 *
 * [request] asks the server for an author's newest listen unless the cached answer is still fresh (60 s after a
 * listen was found, 10 min after none was) or a request for that author is already out. A failure backs off
 * that author for 5 min; an unsupported answer, or a server without [Capability.Scrobbles], stops every request
 * for that account until the app restarts.
 */
@Singleton
public class LatestListens
    @Inject
    constructor(
        /** Opens the session of an account. */
        private val sessions: SessionProvider,
        /** Tells when answers go stale. */
        private val clock: Clock,
        /** Where the requests run; they outlive the screen that asked. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** The latest listen of each author that has one, by account and then author id. */
        private val listens = MutableStateFlow<Map<AccountKey, Map<String, Scrobble>>>(emptyMap())

        /** When the answer about each author goes stale. */
        private val freshUntil = ConcurrentHashMap<Pair<AccountKey, String>, Instant>()

        /** The authors a request is out or waiting for. */
        private val inFlight: MutableSet<Pair<AccountKey, String>> = ConcurrentHashMap.newKeySet()

        /** The accounts whose server keeps no listens, which are asked nothing more. */
        private val stopped: MutableSet<AccountKey> = ConcurrentHashMap.newKeySet()

        /** The answers with a listen since the last summary line. */
        private val found = AtomicInteger()

        /** The answers without a listen since the last summary line. */
        private val empty = AtomicInteger()

        /** The failed requests since the last summary line. */
        private val failed = AtomicInteger()

        /** Limits how many requests are out at once. */
        private val gate = Semaphore(permits = MAX_PARALLEL_REQUESTS)

        /** The latest listen of each author, by author id, for each account. Authors without one are absent. */
        public fun latest(account: AccountKey): Flow<Map<String, Scrobble>> =
            listens.map { it[account].orEmpty() }.distinctUntilChanged()

        /**
         * Asks for the latest listen of the author [authorId], seen as [account], unless a fresh answer or a
         * request is there.
         */
        public fun request(
            account: AccountKey,
            authorId: String,
        ) {
            if (account in stopped) return
            val key = account to authorId
            val until = freshUntil[key]
            if (until != null && until > clock.now()) return
            if (!inFlight.add(key)) return
            scope.launch {
                try {
                    gate.withPermit { fetch(account = account, authorId = authorId) }
                } finally {
                    inFlight.remove(key)
                    if (inFlight.isEmpty()) summarize()
                }
            }
        }

        /** Logs one line counting the answers since the last one, if there were any. */
        private fun summarize() {
            val hits = found.getAndSet(0)
            val misses = empty.getAndSet(0)
            val errors = failed.getAndSet(0)
            if (hits + misses + errors > 0) debug("listens fetched: $hits found, $misses none, $errors failed")
        }

        /** Asks the server for the newest listen of [authorId] and keeps what it answers. */
        private suspend fun fetch(
            account: AccountKey,
            authorId: String,
        ) {
            // The account may have been stopped while this request waited for its turn.
            if (account in stopped) return
            val session = sessions.session(account)
            if (session == null) {
                debug("no session for the account")
                backOff(account = account, authorId = authorId)
                return
            }
            when (val outcome = outcomeFor(session = session, authorId = authorId)) {
                is Outcome.Success -> {
                    remember(account = account, authorId = authorId, newest = outcome.value.items.firstOrNull())
                }

                is Outcome.Failure -> {
                    fail(account = account, authorId = authorId, error = outcome.error)
                }
            }
        }

        /** What [session] answers about [authorId]; a server without listens is not asked. */
        private suspend fun outcomeFor(
            session: AccountSession,
            authorId: String,
        ): Outcome<Page<Scrobble>> =
            if (session.capabilities.has(Capability.Scrobbles)) {
                session.scrobbles.scrobbles(accountId = authorId, cursor = null, limit = 1)
            } else {
                Outcome.Failure(SessionError.Unsupported(Capability.Scrobbles))
            }

        /** Stores [newest] as the listen of [authorId], or removes the author when there is none. */
        private fun remember(
            account: AccountKey,
            authorId: String,
            newest: Scrobble?,
        ) {
            listens.update { all ->
                val known = all[account].orEmpty()
                val next = if (newest == null) known - authorId else known + (authorId to newest)
                all + (account to next)
            }
            val freshFor = if (newest == null) FRESH_AFTER_EMPTY else FRESH_AFTER_HIT
            freshUntil[account to authorId] = clock.now() + freshFor
            val counter = if (newest == null) empty else found
            val _ = counter.incrementAndGet()
        }

        /** Handles a failed request: stops the account when listens are unsupported, else backs off the author. */
        private fun fail(
            account: AccountKey,
            authorId: String,
            error: SessionError,
        ) {
            if (error is SessionError.Unsupported) {
                stop(account)
            } else {
                val _ = failed.incrementAndGet()
                backOff(account = account, authorId = authorId)
            }
        }

        /** Leaves the author [authorId] alone for a while. */
        private fun backOff(
            account: AccountKey,
            authorId: String,
        ) {
            freshUntil[account to authorId] = clock.now() + BACKOFF_AFTER_FAILURE
        }

        /** Asks nothing more for [account] while the app runs. */
        private fun stop(account: AccountKey) {
            stopped += account
            debug("listens unsupported, stopped for ${account.server.origin}")
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
