package zone.thewired.droid.core.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import zone.thewired.droid.core.datastore.TokenStore
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.session.AccountSession

/**
 * A [SessionProvider] that opens each account's session once through the adapter of its protocol
 * and keeps it, until the account is removed or its capabilities change.
 */
public class DefaultSessionProvider(
    /** Finds the adapter of an account's protocol. */
    private val registry: ProtocolRegistry,
    /** Where the tokens are kept. */
    private val tokens: TokenStore,
    /** Tells which accounts exist. */
    private val accounts: AccountRepository,
) : SessionProvider {
    /** Guards [sessions], so two callers never open the same session twice. */
    private val lock = Mutex()

    /** The sessions opened so far, by account, each with the capabilities it was opened with. */
    private val sessions = mutableMapOf<AccountKey, Pair<Capabilities, AccountSession>>()

    override suspend fun session(account: AccountKey): AccountSession? =
        lock.withLock {
            val stored = accounts.accounts.first()
            sessions.keys.retainAll(stored.map { it.key }.toSet())
            stored.firstOrNull { it.key == account }?.let { current(it) }
        }

    /** The kept session of [details] while its capabilities still match, else a newly opened one. */
    private suspend fun current(details: StoredAccount): AccountSession? {
        val cached = sessions[details.key]?.takeIf { it.first == details.capabilities }?.second
        return cached ?: open(details)?.also { sessions[details.key] = details.capabilities to it }
    }

    /** A new session for [details], or null when it has no token or its protocol no adapter. */
    private suspend fun open(details: StoredAccount): AccountSession? {
        val token = tokens.load(details.key) ?: return null
        val adapter = registry.adapter(details.key.protocol) ?: return null
        return adapter.openSession(details.key, token, details.capabilities)
    }
}
