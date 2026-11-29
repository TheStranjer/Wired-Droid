package zone.thewired.droid.core.data.signin

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import zone.thewired.droid.core.datastore.TokenCipher

/**
 * A [PendingSignInStore] that keeps the sign-in as one JSON document in [dataStore], encrypted by
 * [cipher] because it holds the client secret and the PKCE verifier.
 */
internal class DataStorePendingSignInStore(
    /** Where the encrypted document is written. */
    private val dataStore: DataStore<Preferences>,
    /** Encrypts the document before it is written and decrypts it on load. */
    private val cipher: TokenCipher,
) : PendingSignInStore {
    override suspend fun save(pending: PendingSignIn) {
        val json = JSON.encodeToString(PendingSignInDto.serializer(), pending.toDto())
        val encrypted = cipher.encrypt(plaintext = json, associatedData = ASSOCIATED_DATA)
        dataStore.edit { preferences -> preferences[PENDING] = encrypted }
    }

    override suspend fun load(): PendingSignIn? {
        val encrypted = dataStore.data.first()[PENDING] ?: return null
        val json = cipher.decrypt(ciphertext = encrypted, associatedData = ASSOCIATED_DATA) ?: return null
        return try {
            JSON.decodeFromString(PendingSignInDto.serializer(), json).toPending()
        } catch (ignored: SerializationException) {
            null
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences -> preferences.remove(PENDING) }
    }

    private companion object {
        /** The key of the encrypted document. */
        val PENDING = stringPreferencesKey("pending-sign-in")

        /** Binds the ciphertext to this use, so it cannot be replaced by another stored secret. */
        const val ASSOCIATED_DATA = "pending-sign-in"

        /** Reads and writes the stored form. */
        val JSON = Json { ignoreUnknownKeys = true }
    }
}
