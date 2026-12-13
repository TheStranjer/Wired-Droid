package zone.thewired.droid

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.signout.AccountSignOut
import zone.thewired.droid.core.datastore.TokenStore
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.feature.settings.AccountsViewModel

/** Shared fakes of the tests that list accounts and sign them out. */
internal object AccountsTestDoubles {
    /** A view model of the accounts screen over [accounts], whose sign-outs have no server to tell. */
    fun accountsViewModel(accounts: AccountRepository): AccountsViewModel {
        val log = LogSink { _, _, _ -> }
        val signOuts =
            AccountSignOut(
                accounts = accounts,
                sessions = SessionProvider { null },
                tokens = MemoryTokenStore(),
                registry = ProtocolRegistry(emptySet()),
                steps = emptySet(),
                scope = CoroutineScope(SupervisorJob()),
                log = log,
            )
        return AccountsViewModel(
            accounts = accounts,
            signOuts = signOuts,
            sessions = SessionProvider { null },
            timelines = TimelineTestDoubles.FakeDefaultTimelines(),
            log = log,
        )
    }

    /** A token store held in memory. */
    class MemoryTokenStore : TokenStore {
        private val tokens = mutableMapOf<AccountKey, String>()
        private val clientCredentials = mutableMapOf<AccountKey, String>()

        override suspend fun save(
            account: AccountKey,
            token: String,
        ) {
            tokens[account] = token
        }

        override suspend fun load(account: AccountKey): String? = tokens[account]

        override suspend fun saveClientCredentials(
            account: AccountKey,
            credentials: String,
        ) {
            clientCredentials[account] = credentials
        }

        override suspend fun loadClientCredentials(account: AccountKey): String? = clientCredentials[account]

        override suspend fun delete(account: AccountKey) {
            tokens -= account
            clientCredentials -= account
        }
    }
}
