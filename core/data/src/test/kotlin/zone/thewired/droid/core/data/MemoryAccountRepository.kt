package zone.thewired.droid.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import zone.thewired.droid.core.model.AccountKey

/** An account list held in memory; the active account is always the first. */
internal class MemoryAccountRepository : AccountRepository {
    private val list = MutableStateFlow<List<StoredAccount>>(emptyList())

    override val accounts: Flow<List<StoredAccount>> = list

    override val activeAccount: Flow<StoredAccount?> = list.map { it.firstOrNull() }

    override suspend fun add(
        account: StoredAccount,
        token: String,
    ) {
        list.value = list.value + account
    }

    override suspend fun remove(key: AccountKey) {
        list.value = list.value.filterNot { it.key == key }
    }

    override suspend fun setActive(key: AccountKey) = Unit
}
