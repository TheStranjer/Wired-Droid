package zone.thewired.droid.core.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import zone.thewired.droid.core.datastore.TokenStore
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.session.AccountSession

/**
 * A [SessionProvider] that opens each account's session once through the adapter of its protocol
 * and keeps it, until the account is removed.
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

    /** The sessions opened so far, by account. */
    private val sessions = mutableMapOf<AccountKey, AccountSession>()

    override suspend fun session(account: AccountKey): AccountSession? =
        lock.withLock {
            val stored = accounts.accounts.first()
            sessions.keys.retainAll(stored.map { it.key }.toSet())
            sessions[account] ?: open(account, stored)?.also { sessions[account] = it }
        }

    /** A new session for [account], or null when it is not among [stored], has no token or has no adapter. */
    private suspend fun open(
        account: AccountKey,
        stored: List<StoredAccount>,
    ): AccountSession? {
        val details = stored.firstOrNull { it.key == account } ?: return null
        val token = tokens.load(account) ?: return null
        val adapter = registry.adapter(account.protocol) ?: return null
        return adapter.openSession(account, token, details.capabilities)
    }
}
