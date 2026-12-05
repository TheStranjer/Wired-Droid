package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.nowplaying.PlayerMode
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class DataStoreAutoScrobbleRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val everything =
        AutoScrobbleSettings(
            optIn = AutoScrobbleOptIn.On,
            playerModes = mapOf("app.one" to PlayerMode.Ask, "app.two" to PlayerMode.Never),
            accountPlayers =
                mapOf("proto a.example 1" to setOf("app.one", "app.two"), "proto b.example 2" to emptySet()),
            accountNamedPlayers =
                mapOf("proto a.example 1" to setOf("app.one"), "proto b.example 2" to setOf("app.two")),
            seenPlayers = setOf("app.one", "app.two", "app.three"),
            isPriorityBypassed = true,
            priorityOrder = listOf("app.two", "app.one"),
            visibility = Visibility.Unlisted,
            isKeptListening = true,
        )

    private fun TestScope.openDataStore(scope: CoroutineScope = backgroundScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "auto_scrobble.preferences_pb") }

    @Test
    fun `starts with the defaults`() =
        runTest {
            val repository = DataStoreAutoScrobbleRepository(openDataStore())
            assertEquals(AutoScrobbleSettings(), repository.settings.first())
        }

    @Test
    fun `keeps every field`() =
        runTest {
            val job = Job()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler) + job)
            val repository = DataStoreAutoScrobbleRepository(openDataStore(scope))
            repository.update { everything }
            assertEquals(everything, repository.settings.first())
            // DataStore allows one live instance per file, so the first must be finished before reopening.
            job.cancelAndJoin()
            assertEquals(everything, DataStoreAutoScrobbleRepository(openDataStore()).settings.first())
        }

    @Test
    fun `does not keep listening by default`() =
        runTest {
            assertFalse(DataStoreAutoScrobbleRepository(openDataStore()).settings.first().isKeptListening)
        }

    @Test
    fun `names no app by default`() =
        runTest {
            val repository = DataStoreAutoScrobbleRepository(openDataStore())
            assertEquals(emptyMap(), repository.settings.first().accountNamedPlayers)
        }

    @Test
    fun `removes the names of an account a transform drops`() =
        runTest {
            val dataStore = openDataStore()
            val repository = DataStoreAutoScrobbleRepository(dataStore)
            repository.update { everything }

            repository.update { it.copy(accountNamedPlayers = it.accountNamedPlayers - "proto a.example 1") }

            val names =
                dataStore.data
                    .first()
                    .asMap()
                    .keys
                    .map { key -> key.name }
                    .filter { it.startsWith("names:") }
            assertEquals(listOf("names:proto b.example 2"), names)
        }

    @Test
    fun `forgets what a transform drops`() =
        runTest {
            val repository = DataStoreAutoScrobbleRepository(openDataStore())
            repository.update { everything }
            val oneMode = mapOf("app.two" to PlayerMode.Never)
            val oneAccount = mapOf("proto b.example 2" to emptySet<String>())
            repository.update { it.copy(playerModes = oneMode, accountPlayers = oneAccount) }
            assertEquals(
                everything.copy(playerModes = oneMode, accountPlayers = oneAccount),
                repository.settings.first(),
            )
            repository.update { it.copy(priorityOrder = emptyList()) }
            assertEquals(emptyList(), repository.settings.first().priorityOrder)
        }

    @Test
    fun `reads unknown values as defaults`() =
        runTest {
            val dataStore = openDataStore()
            dataStore.edit { preferences ->
                preferences[stringPreferencesKey("opt_in")] = "Maybe"
                preferences[stringPreferencesKey("mode:a")] = "Sometimes"
                preferences[stringPreferencesKey("visibility")] = "Secret"
            }
            val settings = DataStoreAutoScrobbleRepository(dataStore).settings.first()
            assertEquals(AutoScrobbleOptIn.Undecided, settings.optIn)
            assertEquals(emptyMap(), settings.playerModes)
            assertEquals(Visibility.Public, settings.visibility)
        }
}
