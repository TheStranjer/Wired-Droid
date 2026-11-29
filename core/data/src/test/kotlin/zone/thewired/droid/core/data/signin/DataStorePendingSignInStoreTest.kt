package zone.thewired.droid.core.data.signin

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import zone.thewired.droid.core.data.signin.SignInDoubles.ReversingCipher
import zone.thewired.droid.core.protocol.Capability
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class DataStorePendingSignInStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val cipher = ReversingCipher()
    private val key = stringPreferencesKey("pending-sign-in")

    private fun TestScope.openDataStore(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "pending.preferences_pb") }

    /** Stores [json] as the encrypted document, as if an older or damaged version had written it. */
    private suspend fun DataStore<Preferences>.writeDocument(json: String) {
        edit { it[key] = cipher.encrypt(json, "pending-sign-in") }
    }

    /** Stores [dto] as the encrypted document. */
    private suspend fun DataStore<Preferences>.writeDocument(dto: PendingSignInDto) {
        writeDocument(Json.encodeToString(PendingSignInDto.serializer(), dto))
    }

    private fun storedDto() = SignInDoubles.pending.toDto()

    @Test
    fun `loads nothing before anything is saved`() =
        runTest {
            assertNull(DataStorePendingSignInStore(openDataStore(), cipher).load())
        }

    @Test
    fun `saves, loads and clears the pending sign in`() =
        runTest {
            val store = DataStorePendingSignInStore(openDataStore(), cipher)
            store.save(SignInDoubles.pending)
            assertEquals(SignInDoubles.pending, store.load())
            store.clear()
            assertNull(store.load())
        }

    @Test
    fun `saving again replaces the earlier sign in`() =
        runTest {
            val store = DataStorePendingSignInStore(openDataStore(), cipher)
            store.save(SignInDoubles.pending)
            val newer = SignInDoubles.pending.copy(state = SignInDoubles.state.copy(redirectUri = "app://other"))
            store.save(newer)
            assertEquals(newer, store.load())
        }

    @Test
    fun `encrypts the document with the pending sign in's associated data`() =
        runTest {
            DataStorePendingSignInStore(openDataStore(), cipher).save(SignInDoubles.pending)
            assertEquals(listOf("pending-sign-in"), cipher.associated)
        }

    @Test
    fun `the stored bytes do not contain the client secret or the verifier`() =
        runTest {
            val dataStore = openDataStore()
            DataStorePendingSignInStore(dataStore, cipher).save(SignInDoubles.pending)
            val stored = dataStore.data.first()[key]
            assertNotNull(stored)
            assertFalse("s3cret-client" in stored)
            assertFalse("verifier-value" in stored)
            val bytes = File(folder.root, "pending.preferences_pb").readBytes().toString(Charsets.ISO_8859_1)
            assertFalse("s3cret-client" in bytes)
            assertFalse("verifier-value" in bytes)
        }

    @Test
    fun `an undecryptable entry loads as null`() =
        runTest {
            val dataStore = openDataStore()
            dataStore.edit { it[key] = "not made by this cipher" }
            assertNull(DataStorePendingSignInStore(dataStore, cipher).load())
        }

    @Test
    fun `a corrupt document loads as null`() =
        runTest {
            val dataStore = openDataStore()
            dataStore.writeDocument("{ this is not json")
            assertNull(DataStorePendingSignInStore(dataStore, cipher).load())
        }

    @Test
    fun `a document with an unreadable server loads as null`() =
        runTest {
            val dataStore = openDataStore()
            dataStore.writeDocument(storedDto().copy(server = "http://x"))
            assertNull(DataStorePendingSignInStore(dataStore, cipher).load())
        }

    @Test
    fun `a document with an unreadable protocol loads as null`() =
        runTest {
            val dataStore = openDataStore()
            dataStore.writeDocument(storedDto().copy(protocol = "BAD"))
            assertNull(DataStorePendingSignInStore(dataStore, cipher).load())
        }

    @Test
    fun `unknown capability names are dropped`() =
        runTest {
            val dataStore = openDataStore()
            dataStore.writeDocument(storedDto().copy(capabilities = listOf("Polls", "NoSuchCapability")))
            val loaded = assertNotNull(DataStorePendingSignInStore(dataStore, cipher).load())
            assertEquals(setOf(Capability.Polls), loaded.capabilities.features)
        }
}
