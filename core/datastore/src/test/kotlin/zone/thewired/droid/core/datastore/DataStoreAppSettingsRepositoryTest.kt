package zone.thewired.droid.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DataStoreAppSettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.openStore() =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "settings.preferences_pb") }

    private fun TestScope.openRepository() = DataStoreAppSettingsRepository(openStore())

    @Test
    fun `an empty store reads as the defaults`() =
        runTest {
            val settings = openRepository().settings.first()
            assertEquals(AppSettings(), settings)
            assertEquals(true, settings.areListensShown)
            assertEquals(true, settings.isListenSourceShown)
            assertEquals(2, settings.listenMaxAgeAmount)
            assertEquals(ListenAgeUnit.Days, settings.listenMaxAgeUnit)
        }

    @Test
    fun `the listen display is updated and read back`() =
        runTest {
            val repository = openRepository()
            repository.update {
                it.copy(areListensShown = false, listenMaxAgeAmount = 30, listenMaxAgeUnit = ListenAgeUnit.Minutes)
            }
            assertEquals(
                AppSettings(
                    areListensShown = false,
                    listenMaxAgeAmount = 30,
                    listenMaxAgeUnit = ListenAgeUnit.Minutes,
                ),
                repository.settings.first(),
            )
        }

    @Test
    fun `hiding the listen source is updated and read back`() =
        runTest {
            val repository = openRepository()
            repository.update { it.copy(isListenSourceShown = false) }
            assertEquals(AppSettings(isListenSourceShown = false), repository.settings.first())
        }

    @Test
    fun `an unknown listen age unit reads as days`() =
        runTest {
            val store = openStore()
            store.edit { it[stringPreferencesKey("listen_max_age_unit")] = "Weeks" }
            val settings = DataStoreAppSettingsRepository(store).settings.first()
            assertEquals(ListenAgeUnit.Days, settings.listenMaxAgeUnit)
        }

    @Test
    fun `each field is updated and read back`() =
        runTest {
            val repository = openRepository()
            repository.update { it.copy(themeId = "lain") }
            assertEquals(AppSettings(themeId = "lain"), repository.settings.first())
            repository.update { it.copy(areAvatarsShown = false) }
            assertEquals(AppSettings(themeId = "lain", areAvatarsShown = false), repository.settings.first())
            repository.update { it.copy(isMediaShown = false) }
            assertEquals(
                AppSettings(themeId = "lain", areAvatarsShown = false, isMediaShown = false),
                repository.settings.first(),
            )
        }

    @Test
    fun `the active account is set and then cleared`() =
        runTest {
            val repository = openRepository()
            repository.update { it.copy(activeAccount = "proto:example.social:1") }
            assertEquals("proto:example.social:1", repository.settings.first().activeAccount)
            repository.update { it.copy(activeAccount = null) }
            assertNull(repository.settings.first().activeAccount)
        }

    @Test
    fun `push is off until it is turned on, and stays on`() =
        runTest {
            val repository = openRepository()
            assertEquals(false, repository.settings.first().isPushEnabled)
            repository.update { it.copy(isPushEnabled = true) }
            assertEquals(true, repository.settings.first().isPushEnabled)
        }

    @Test
    fun `the update settings default to on, no skip and never checked`() =
        runTest {
            val settings = openRepository().settings.first()
            assertEquals(true, settings.isUpdateCheckEnabled)
            assertNull(settings.skippedUpdateCode)
            assertNull(settings.lastUpdateCheckMillis)
        }

    @Test
    fun `the update settings are updated and read back`() =
        runTest {
            val repository = openRepository()
            repository.update { current ->
                current.copy(
                    isUpdateCheckEnabled = false,
                    skippedUpdateCode = 1_001_000,
                    lastUpdateCheckMillis = 5_000_000_000L,
                )
            }
            assertEquals(
                AppSettings(
                    isUpdateCheckEnabled = false,
                    skippedUpdateCode = 1_001_000,
                    lastUpdateCheckMillis = 5_000_000_000L,
                ),
                repository.settings.first(),
            )
        }

    @Test
    fun `the skipped code and the last check are removed when set to null`() =
        runTest {
            val repository = openRepository()
            repository.update { it.copy(skippedUpdateCode = 1_001_000, lastUpdateCheckMillis = 42L) }
            repository.update { it.copy(skippedUpdateCode = null, lastUpdateCheckMillis = null) }
            val settings = repository.settings.first()
            assertNull(settings.skippedUpdateCode)
            assertNull(settings.lastUpdateCheckMillis)
        }

    @Test
    fun `the text size defaults to the system's`() =
        runTest {
            assertEquals(100, openRepository().settings.first().textScalePercent)
        }

    @Test
    fun `the text size is updated and read back`() =
        runTest {
            val repository = openRepository()
            repository.update { it.copy(textScalePercent = 130) }
            assertEquals(130, repository.settings.first().textScalePercent)
        }

    @Test
    fun `an out-of-range text size reads as the nearest end`() =
        runTest {
            val repository = openRepository()
            repository.update { it.copy(textScalePercent = 300) }
            assertEquals(200, repository.settings.first().textScalePercent)
        }

    @Test
    fun `two updates in a row compose`() =
        runTest {
            val repository = openRepository()
            repository.update { it.copy(themeId = "bnet") }
            repository.update { it.copy(activeAccount = "a") }
            assertEquals(AppSettings(themeId = "bnet", activeAccount = "a"), repository.settings.first())
        }
}
