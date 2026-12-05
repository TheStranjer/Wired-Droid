package zone.thewired.droid.core.data.listens

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import zone.thewired.droid.core.protocol.session.SessionError

/** The name this class writes its log lines under. */
private const val LOG_TAG = "ListenDelivery"

/** The lowest HTTP status that says the server itself is at fault, which may pass. */
private const val FIRST_SERVER_FAULT = 500

/**
 * Posts queued listens: each confirmed listen to each of its accounts, through their sessions. A listen stays
 * queued for an account while posting fails in a way that may pass (the network, a busy or broken server); an
 * account that is gone, cannot take listens or refuses is dropped. Writes breadcrumbs to the log.
 */
public class ListenDelivery(
    /** Where listens wait. */
    private val queue: ListenQueue,
    /** Gives each account's session. */
    private val sessions: SessionProvider,
    /** Where breadcrumbs go. */
    private val log: LogSink,
) {
    /** Held while posting, so two triggers do not post a listen twice. */
    private val mutex = Mutex()

    /** Queues [listen], then tries to post everything confirmed. */
    public suspend fun submit(listen: PendingListen) {
        queue.add(listen)
        flush()
    }

    /** Tries to post every confirmed listen to every account it waits for; one run at a time. */
    public suspend fun flush() {
        mutex.withLock {
            val listens = queue.listens.first()
            val confirmed = listens.filter { it.isConfirmed }
            note(
                message = "flush: ${listens.size} listens, ${confirmed.size} confirmed",
                level = LogLevel.Debug,
            )
            confirmed.forEach { deliver(it) }
        }
    }

    /** Posts [listen] to each of its accounts, and records those it is done with. */
    private suspend fun deliver(listen: PendingListen) {
        listen.accounts.forEach { account ->
            if (post(listen = listen, account = account)) queue.markDone(id = listen.id, account = account)
        }
    }

    /** Posts [listen] to [account]; true when the account is done with it, false to try again later. */
    private suspend fun post(
        listen: PendingListen,
        account: String,
    ): Boolean {
        val key = AccountKey.parse(account) ?: return drop(listen = listen, account = account, reason = "bad key")
        val session = sessions.session(key) ?: return drop(listen = listen, account = account, reason = "no session")
        if (!session.capabilities.has(Capability.Scrobbles)) {
            return drop(listen = listen, account = account, reason = "Unsupported")
        }
        val sent = listen.draftFor(account = account, capabilities = session.capabilities)
        return when (val outcome = session.scrobbles.scrobble(sent)) {
            is Outcome.Success -> {
                note("posted ${listen.id} to $account")
                true
            }

            is Outcome.Failure -> {
                settle(listen = listen, account = account, error = outcome.error)
            }
        }
    }

    /** The draft as [account] gets it: with the app's name only when it asked for it and its server keeps it. */
    private fun PendingListen.draftFor(
        account: String,
        capabilities: Capabilities,
    ): ScrobbleDraft =
        if (account in namedFor && capabilities.has(Capability.ScrobbleSource)) draft else draft.copy(source = "")

    /** Whether [account] is done with [listen] after posting it failed with [error]. */
    private fun settle(
        listen: PendingListen,
        account: String,
        error: SessionError,
    ): Boolean {
        val reason = error::class.simpleName.orEmpty()
        if (!error.isWorthRetrying()) return drop(listen = listen, account = account, reason = reason)
        note("kept ${listen.id} for $account: $reason")
        return false
    }

    /** Notes that [listen] will not be posted to [account] because of [reason]; always true: done with it. */
    private fun drop(
        listen: PendingListen,
        account: String,
        reason: String,
    ): Boolean {
        note(message = "dropped ${listen.id} for $account: $reason", level = LogLevel.Warn)
        return true
    }

    /** Writes one step to the log, at [level]. */
    private fun note(
        message: String,
        level: LogLevel = LogLevel.Info,
    ) {
        log.log(level = level, tag = LOG_TAG, message = message)
    }

    /** Whether a later try may succeed where this one failed. */
    private fun SessionError.isWorthRetrying(): Boolean =
        when (this) {
            is SessionError.Network, is SessionError.RateLimited -> true

            is SessionError.Server -> status >= FIRST_SERVER_FAULT

            is SessionError.Unauthorized,
            is SessionError.Forbidden,
            is SessionError.NotFound,
            is SessionError.Unsupported,
            -> false
        }
}
