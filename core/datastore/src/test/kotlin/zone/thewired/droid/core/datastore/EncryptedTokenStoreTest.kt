package zone.thewired.droid.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EncryptedTokenStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val alice = AccountKey(ProtocolId("proto"), ServerAddress("example.social"), "1")
    private val bob = AccountKey(ProtocolId("proto"), ServerAddress("example.social"), "2")

    private fun TestScope.openDataStore() =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "tokens.preferences_pb") }

    @Test
    fun `saves, loads and deletes a token`() =
        runTest {
            val store = EncryptedTokenStore(openDataStore(), ReversingCipher())
            store.save(alice, "token-a")
            assertEquals("token-a", store.load(alice))
            store.save(alice, "token-b")
            assertEquals("token-b", store.load(alice))
            store.delete(alice)
            assertNull(store.load(alice))
        }

    @Test
    fun `loading an unknown account returns null`() =
        runTest {
            assertNull(EncryptedTokenStore(openDataStore(), ReversingCipher()).load(alice))
        }

    @Test
    fun `accounts do not see each other's tokens`() =
        runTest {
            val store = EncryptedTokenStore(openDataStore(), ReversingCipher())
            store.save(alice, "token-a")
            assertNull(store.load(bob))
            store.save(bob, "token-b")
            store.delete(alice)
            assertEquals("token-b", store.load(bob))
        }

    @Test
    fun `the stored value is not the token`() =
        runTest {
            val dataStore = openDataStore()
            EncryptedTokenStore(dataStore, ReversingCipher()).save(alice, "token-a")
            val raw = dataStore.data.first()[stringPreferencesKey("token:" + alice.storageKey)]
            assertNotEquals("token-a", raw)
            assertEquals(ReversingCipher().encrypt("token-a", alice.storageKey), raw)
        }

    @Test
    fun `a token that cannot be decrypted loads as null`() =
        runTest {
            val dataStore = openDataStore()
            EncryptedTokenStore(dataStore, ReversingCipher()).save(alice, "token-a")
            assertNull(EncryptedTokenStore(dataStore, RejectingCipher()).load(alice))
        }

    @Test
    fun `saves, loads and deletes client credentials`() =
        runTest {
            val store = EncryptedTokenStore(openDataStore(), ReversingCipher())
            store.save(alice, "token-a")
            store.saveClientCredentials(alice, "creds-a")
            assertEquals("creds-a", store.loadClientCredentials(alice))
            store.delete(alice)
            assertNull(store.load(alice))
            assertNull(store.loadClientCredentials(alice))
        }

    @Test
    fun `credentials load as null when none were saved`() =
        runTest {
            assertNull(EncryptedTokenStore(openDataStore(), ReversingCipher()).loadClientCredentials(alice))
        }

    @Test
    fun `credentials that cannot be decrypted load as null`() =
        runTest {
            val dataStore = openDataStore()
            EncryptedTokenStore(dataStore, ReversingCipher()).saveClientCredentials(alice, "creds-a")
            assertNull(EncryptedTokenStore(dataStore, RejectingCipher()).loadClientCredentials(alice))
        }

    @Test
    fun `credentials are bound to their own key`() =
        runTest {
            val dataStore = openDataStore()
            EncryptedTokenStore(dataStore, ReversingCipher()).saveClientCredentials(alice, "creds-a")
            val key = "client:" + alice.storageKey
            val raw = dataStore.data.first()[stringPreferencesKey(key)]
            assertTrue(raw.orEmpty().startsWith("$key|"))
        }

    @Test
    fun `a token alone writes only its key`() =
        runTest {
            val dataStore = openDataStore()
            EncryptedTokenStore(dataStore, ReversingCipher()).save(alice, "token-a")
            val keys: Set<Preferences.Key<*>> =
                dataStore.data
                    .first()
                    .asMap()
                    .keys
            assertEquals(setOf("token:" + alice.storageKey), keys.map { it.name }.toSet())
        }

    /** A reversible stand-in for the real cipher that binds the associated data. */
    private class ReversingCipher : TokenCipher {
        override fun encrypt(
            plaintext: String,
            associatedData: String,
        ): String = associatedData + "|" + plaintext.reversed()

        override fun decrypt(
            ciphertext: String,
            associatedData: String,
        ): String? =
            ciphertext.removePrefix("$associatedData|").takeIf { ciphertext.startsWith("$associatedData|") }?.reversed()
    }

    /** A cipher that authenticates nothing. */
    private class RejectingCipher : TokenCipher {
        override fun encrypt(
            plaintext: String,
            associatedData: String,
        ): String = plaintext

        override fun decrypt(
            ciphertext: String,
            associatedData: String,
        ): String? = null
    }
}
