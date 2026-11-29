package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import zone.thewired.droid.core.model.AccountKey

/**
 * A [TokenStore] that keeps tokens in [dataStore], each encrypted by [cipher]
 * and bound to its account, so a ciphertext cannot be moved to another account.
 */
public class EncryptedTokenStore(
    /** Where the encrypted tokens are written. */
    private val dataStore: DataStore<Preferences>,
    /** Encrypts tokens before they are written and decrypts them on load. */
    private val cipher: TokenCipher,
) : TokenStore {
    override suspend fun save(
        account: AccountKey,
        token: String,
    ) {
        val encrypted = cipher.encrypt(plaintext = token, associatedData = account.storageKey)
        dataStore.edit { preferences -> preferences[keyOf(account)] = encrypted }
    }

    override suspend fun load(account: AccountKey): String? {
        val encrypted = dataStore.data.first()[keyOf(account)] ?: return null
        return cipher.decrypt(ciphertext = encrypted, associatedData = account.storageKey)
    }

    override suspend fun delete(account: AccountKey) {
        dataStore.edit { preferences -> preferences.remove(keyOf(account)) }
    }

    /** The preference key under which [account]'s token is stored. */
    private fun keyOf(account: AccountKey) = stringPreferencesKey(KEY_PREFIX + account.storageKey)

    private companion object {
        /** Starts every token's preference key. */
        const val KEY_PREFIX = "token:"
    }
}
