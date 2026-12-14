package zone.thewired.droid.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import zone.thewired.droid.core.data.timeline.TimelineCache
import zone.thewired.droid.core.database.learning.DeviceImpressionDao
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.datastore.TokenStore
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.ServerLimits
import kotlin.time.Instant

/**
 * An [AccountRepository] that keeps the accounts as JSON in [dataStore], their tokens in [tokens]
 * and the choice of the active account in [settings].
 */
internal class DataStoreAccountRepository(
    /** Where the account list is written. */
    private val dataStore: DataStore<Preferences>,
    /** Where the tokens are kept. */
    private val tokens: TokenStore,
    /** Where the active account is remembered. */
    private val settings: AppSettingsRepository,
    /** Where the account's saved timelines are forgotten when it is removed. */
    private val cache: TimelineCache,
    /** Where what was learned from the account's reading is deleted when it is removed. */
    private val impressions: DeviceImpressionDao,
) : AccountRepository,
    AccountServerUpdates {
    override val accounts: Flow<List<StoredAccount>> = dataStore.data.map { it.toAccounts() }

    override val activeAccount: Flow<StoredAccount?> =
        combine(accounts, settings.settings) { list, current ->
            list.firstOrNull { it.key.storageKey == current.activeAccount } ?: list.firstOrNull()
        }

    override suspend fun add(
        account: StoredAccount,
        token: String,
    ) {
        tokens.save(account.key, token)
        dataStore.edit { preferences ->
            val list = preferences.toAccounts()
            val index = list.indexOfFirst { it.key == account.key }
            val updated = if (index < 0) list + account else list.toMutableList().also { it[index] = account }
            preferences[ACCOUNTS] = updated.toJson()
        }
        setActive(account.key)
    }

    override suspend fun remove(key: AccountKey) {
        tokens.delete(key)
        cache.forgetAccount(key)
        val _ = impressions.deleteAccount(key.storageKey)
        val updated =
            dataStore.edit { preferences ->
                preferences[ACCOUNTS] = preferences.toAccounts().filterNot { it.key == key }.toJson()
            }
        val next = updated.toAccounts().firstOrNull()
        settings.update { current ->
            if (current.activeAccount == key.storageKey) {
                current.copy(activeAccount = next?.run { this.key.storageKey })
            } else {
                current
            }
        }
    }

    override suspend fun setActive(key: AccountKey) {
        settings.update { it.copy(activeAccount = key.storageKey) }
    }

    override suspend fun updateServer(
        key: AccountKey,
        capabilities: Capabilities,
        limits: ServerLimits,
        checkedAt: Instant,
        checkedBy: Int,
    ) {
        dataStore.edit { preferences ->
            val list = preferences.toAccounts()
            if (list.any { it.key == key }) {
                val updated =
                    list.map { stored ->
                        if (stored.key == key) {
                            stored.withServer(
                                capabilities = capabilities,
                                limits = limits,
                                checkedAt = checkedAt,
                                checkedBy = checkedBy,
                            )
                        } else {
                            stored
                        }
                    }
                preferences[ACCOUNTS] = updated.toJson()
            }
        }
    }

    /** The accounts these preferences hold; none when nothing is stored or the JSON is corrupt. */
    private fun Preferences.toAccounts(): List<StoredAccount> {
        val text = this[ACCOUNTS] ?: return emptyList()
        return try {
            JSON.decodeFromString(LIST, text).mapNotNull { it.toAccount() }
        } catch (ignored: SerializationException) {
            emptyList()
        }
    }

    /** These accounts as the JSON text that is stored. */
    private fun List<StoredAccount>.toJson(): String = JSON.encodeToString(LIST, map { it.toDto() })

    private companion object {
        /** The key of the account list. */
        val ACCOUNTS = stringPreferencesKey("accounts")

        /** Reads and writes the stored form; unknown fields are ignored so newer versions' data still loads. */
        val JSON = Json { ignoreUnknownKeys = true }

        /** The serializer of the stored account list. */
        val LIST = ListSerializer(StoredAccountDto.serializer())
    }
}

/** This account with [capabilities] and [limits] found by a check at [checkedAt] by app version [checkedBy]. */
internal fun StoredAccount.withServer(
    capabilities: Capabilities,
    limits: ServerLimits,
    checkedAt: Instant,
    checkedBy: Int,
): StoredAccount =
    copy(capabilities = capabilities, limits = limits, serverCheckedAt = checkedAt, serverCheckedBy = checkedBy)
