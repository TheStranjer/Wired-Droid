package zone.thewired.droid.core.data.streaming

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.StreamEvent

/** How long the connection of an account stays open after its last collector left, in milliseconds. */
private const val STOP_TIMEOUT_MILLIS = 5_000L

/**
 * Shares one streaming connection per account between every screen that wants live updates: the
 * connection opens with the first collector and closes five seconds after the last one left, so a
 * screen change does not reconnect. The shared flows run in [scope].
 */
public class StreamHub(
    private val sessions: SessionProvider,
    private val scope: CoroutineScope,
) {
    /** Guards [shared]. */
    private val lock = Mutex()

    /** The shared flow of each account that was asked for, with the session it streams from. */
    private val shared = mutableMapOf<AccountKey, Pair<AccountSession, Flow<StreamEvent>>>()

    /**
     * The live updates of [account], shared with every other collector of the same account; empty when
     * the account has no session. Updates that arrive while nobody collects are dropped. A collector
     * that arrives after the account's session was reopened, for example with a new token, gets a
     * connection of the new session.
     */
    public fun events(account: AccountKey): Flow<StreamEvent> =
        flow {
            // One line on purpose: a shared flow never completes, so a closing line after emitAll would never run.
            sessions.session(account)?.let { session -> emitAll(lock.withLock { sharedFor(account, session) }) }
        }

    /** The shared flow of [account] while it still streams from [session], else a new one from [session]. */
    private fun sharedFor(
        account: AccountKey,
        session: AccountSession,
    ): Flow<StreamEvent> {
        val kept = shared[account]?.takeIf { it.first === session }?.second
        return kept ?: share(session).also { shared[account] = session to it }
    }

    /** A new shared flow of the live updates of [session]. */
    private fun share(session: AccountSession): Flow<StreamEvent> =
        session.streaming
            .events()
            .shareIn(scope, SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS), replay = 0)
}
