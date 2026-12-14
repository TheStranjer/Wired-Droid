package zone.thewired.droid.core.data.ranking

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.ranking.PersonalModel
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Tests what the DataStore-backed [PersonalModelStore] keeps. */
@RunWith(AndroidJUnit4::class)
class PersonalModelStoreTest {
    /** Explains a failure. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The first account. */
    private val first = SampleData.accountKey()

    /** The second account. */
    private val second = first.copy(userId = "2")

    /** The application the store files belong to. */
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `keeps a model per account`() =
        runTest {
            val store = PersonalModelModule.localModelStore(context)
            assertNull(store.model(first))

            store.save(first, model(rows = 200))
            store.save(second, model(rows = 300))
            store.save(first, model(rows = 400))

            assertEquals(model(rows = 400), store.model(first))
            assertEquals(model(rows = 300), store.model(second))
        }

    @Test
    fun `sharing is off until turned on, per account`() =
        runTest {
            val dataStore = PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("shared-models") }
            val store = DataStorePersonalModelStore(dataStore)
            assertFalse(store.isShared(first))

            store.setShared(first, true)

            assertTrue(store.isShared(first))
            assertFalse(store.isShared(second))
            assertNull(store.model(first))
            store.setShared(first, false)
            assertFalse(store.isShared(first))
        }

    @Test
    fun `a broken stored value reads as no model`() =
        runTest {
            val dataStore = PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("broken-models") }
            val _ =
                dataStore.edit { stored ->
                    stored[stringPreferencesKey(first.storageKey)] = "{"
                    stored[stringPreferencesKey(second.storageKey)] = """{"schema":1}"""
                }
            val store = DataStorePersonalModelStore(dataStore)

            assertNull(store.model(first))
            assertNull(store.model(second))
        }

    /** A model trained on [rows] impressions. */
    private fun model(rows: Int): PersonalModel =
        PersonalModel(schema = 1, weights = listOf(0.5, -0.5), bias = 0.25, trainedAtMillis = 7, rows = rows)
}
