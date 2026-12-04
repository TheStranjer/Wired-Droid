package zone.thewired.droid.feature.scrobble

import io.ktor.http.Url
import kotlinx.coroutines.flow.MutableStateFlow
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.trackinfo.LookupResult
import zone.thewired.droid.core.trackinfo.TrackLookup

/** Shared fakes and sample values of this module's tests. */
internal object ScrobbleTestDoubles {
    /** The account that scrobbles, on a server with [features]. */
    fun account(features: Set<Capability> = emptySet()): StoredAccount =
        StoredAccount(
            key = SampleData.accountKey(),
            handle = Handle(user = "me", host = "example.com"),
            displayName = "Me",
            avatarUrl = null,
            capabilities = Capabilities(features),
            limits = ServerLimits.DEFAULT,
        )

    /** A lookup that handles every link and gives the [answer] a test sets. */
    class FakeTrackLookup : TrackLookup {
        override val name: String = "fake"
        override val priority: Int = 0

        /** Every link asked about so far. */
        val asked: MutableList<String> = mutableListOf()

        /** The answer to [lookup]. */
        var answer: suspend () -> LookupResult = { LookupResult.NotHandled }

        override fun handles(url: Url): Boolean = true

        override suspend fun lookup(url: Url): LookupResult {
            asked += url.toString()
            return answer()
        }
    }

    /** An account repository held in memory. */
    class FakeAccountRepository(
        initial: List<StoredAccount> = emptyList(),
    ) : AccountRepository {
        override val accounts = MutableStateFlow(initial)
        override val activeAccount = MutableStateFlow(initial.firstOrNull())

        override suspend fun add(
            account: StoredAccount,
            token: String,
        ) {
            accounts.value = accounts.value + account
        }

        override suspend fun remove(key: AccountKey) {
            accounts.value = accounts.value.filterNot { it.key == key }
        }

        override suspend fun setActive(key: AccountKey) {
            activeAccount.value = accounts.value.firstOrNull { it.key == key }
        }
    }
}
