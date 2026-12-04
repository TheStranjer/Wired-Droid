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
 * and keeps it, until the account is removed, its token is replaced or its capabilities change.
 */
public class DefaultSessionProvider(
    /** Finds the adapter of an account's protocol. */
    private val registry: ProtocolRegistry,
    /** Where the tokens are kept. */
    private val tokens: TokenStore,
    /** Tells which accounts exist. */
    private val accounts: AccountRepository,
) : SessionProvider {
    /** Guards [sessions] and [openedWith], so two callers never open the same session twice. */
    private val lock = Mutex()

    /** The sessions opened so far, by account, each with the capabilities it was opened with. */
    private val sessions = mutableMapOf<AccountKey, Pair<Capabilities, AccountSession>>()

    /** The token each kept session was opened with, so a new token reopens it. */
    private val openedWith = mutableMapOf<AccountKey, String>()

    override suspend fun session(account: AccountKey): AccountSession? =
        lock.withLock {
            val stored = accounts.accounts.first()
            val keys = stored.map { it.key }.toSet()
            sessions.keys.retainAll(keys)
            openedWith.keys.retainAll(keys)
            stored.firstOrNull { it.key == account }?.let { current(it) }
        }

    /**
     * The kept session of [details] while its capabilities and token still match, else a newly opened one;
     * null, and nothing kept, when the account has no token.
     */
    private suspend fun current(details: StoredAccount): AccountSession? {
        val token = tokens.load(details.key)
        if (token == null) {
            forget(details.key)
            return null
        }
        val cached =
            sessions[details.key]
                ?.takeIf { it.first == details.capabilities && openedWith[details.key] == token }
                ?.second
        return cached ?: open(details, token)?.also { opened ->
            sessions[details.key] = details.capabilities to opened
            openedWith[details.key] = token
        }
    }

    /** A new session for [details] that talks with [token], or null when its protocol has no adapter. */
    private fun open(
        details: StoredAccount,
        token: String,
    ): AccountSession? {
        val adapter = registry.adapter(details.key.protocol) ?: return null
        return adapter.openSession(details.key, token, details.capabilities)
    }

    /** Drops what is kept for [key]. */
    private fun forget(key: AccountKey) {
        sessions.remove(key)
        openedWith.remove(key)
    }
}
