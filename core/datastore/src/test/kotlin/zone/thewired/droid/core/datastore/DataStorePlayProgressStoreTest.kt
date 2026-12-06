package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import zone.thewired.droid.core.nowplaying.PlayProgress
import zone.thewired.droid.core.nowplaying.RawTrack
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class DataStorePlayProgressStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val track =
        RawTrack(
            title = "Duvet",
            artist = "bôa",
            album = "Twilight",
            albumArtist = "Various",
            lengthMillis = 200_000,
            composer = "Jasmine Rodgers",
            mediaId = "media",
            videoId = "video",
            queueMediaId = "queue",
            artUri = "content://art",
        )

    private val saved =
        SavedPlays(
            savedAt = Instant.fromEpochMilliseconds(1_000_000),
            plays =
                mapOf(
                    "a" to PlayProgress(track = track, playedMillis = 60_000, isCounted = true),
                    "b" to PlayProgress(track = RawTrack("Radio"), playedMillis = 5_000, isCounted = false),
                ),
        )

    private fun TestScope.openDataStore(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "play_progress.preferences_pb")
        }

    @Test
    fun `saved plays are read back`() =
        runTest {
            val store = DataStorePlayProgressStore(openDataStore())
            store.save(saved)
            assertEquals(saved, store.saved())
        }

    @Test
    fun `an empty store answers null`() =
        runTest {
            assertNull(DataStorePlayProgressStore(openDataStore()).saved())
        }

    @Test
    fun `clear forgets the saved plays`() =
        runTest {
            val store = DataStorePlayProgressStore(openDataStore())
            store.save(saved)
            store.clear()
            assertNull(store.saved())
        }

    @Test
    fun `an unreadable string answers null`() =
        runTest {
            val dataStore = openDataStore()
            dataStore.edit { it[stringPreferencesKey("plays")] = "not json" }
            assertNull(DataStorePlayProgressStore(dataStore).saved())
        }
}
