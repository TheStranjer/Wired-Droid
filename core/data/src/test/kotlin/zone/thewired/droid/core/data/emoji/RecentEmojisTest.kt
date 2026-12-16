package zone.thewired.droid.core.data.emoji

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.SampleData
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks which emoji each account keeps as recent, and in what order. */
@RunWith(AndroidJUnit4::class)
class RecentEmojisTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** Holds the file of the lists. */
    @get:Rule
    val folder = TemporaryFolder()

    /** The account under test. */
    private val key = SampleData.accountKey()

    /** A second account on the same server. */
    private val other = key.copy(userId = "2")

    /** A custom emoji of the account's own server. */
    private val blobcat = RecentEmoji("blobcat", "https://p/blobcat.png")

    @Test
    fun `an account with nothing picked has no recent emoji`() =
        runTest {
            assertEquals(emptyList<RecentEmoji>(), recents().observe(key).first())
        }

    @Test
    fun `the last picked comes first`() =
        runTest {
            val recents = recents()
            recents.use(key, RecentEmoji("🔥"))
            recents.use(key, RecentEmoji("👍"))
            recents.use(key, blobcat)
            assertEquals(listOf(blobcat, RecentEmoji("👍"), RecentEmoji("🔥")), recents.observe(key).first())
        }

    @Test
    fun `picking an emoji again moves it to the front without repeating it`() =
        runTest {
            val recents = recents()
            recents.use(key, RecentEmoji("🔥"))
            recents.use(key, RecentEmoji("👍"))
            recents.use(key, RecentEmoji("🔥"))
            assertEquals(listOf(RecentEmoji("🔥"), RecentEmoji("👍")), recents.observe(key).first())
        }

    @Test
    fun `keeps the newest 32`() =
        runTest {
            val recents = recents()
            val picked = (1..40).map { RecentEmoji("emoji$it") }
            picked.forEach { recents.use(key, it) }
            assertEquals(picked.reversed().take(RECENT_EMOJI_LIMIT), recents.observe(key).first())
            assertEquals(32, recents.observe(key).first().size)
        }

    @Test
    fun `accounts keep separate lists`() =
        runTest {
            val recents = recents()
            recents.use(key, RecentEmoji("🔥"))
            recents.use(other, RecentEmoji("👍"))
            assertEquals(listOf(RecentEmoji("🔥")), recents.observe(key).first())
            assertEquals(listOf(RecentEmoji("👍")), recents.observe(other).first())
        }

    @Test
    fun `a list that cannot be read counts as empty`() =
        runTest {
            val dataStore = dataStore()
            val recents = DataStoreRecentEmojis(dataStore = dataStore, log = diagnostics.log)
            val _ = dataStore.edit { it[stringPreferencesKey("recent ${key.storageKey}")] = "not json" }
            assertEquals(emptyList<RecentEmoji>(), recents.observe(key).first())
            recents.use(key, RecentEmoji("🔥"))
            assertEquals(listOf(RecentEmoji("🔥")), recents.observe(key).first())
        }

    @Test
    fun `a remote custom emoji keeps its host and image`() =
        runTest {
            val recents = recents()
            val remote = RecentEmoji("foxtan@poster.place", "https://p/f.png")
            recents.use(key, remote)
            assertEquals(listOf(remote), recents.observe(key).first())
        }

    @Test
    fun `the module builds the store`() =
        runTest {
            val recents =
                RecentEmojisModule.recentEmojis(
                    context = ApplicationProvider.getApplicationContext<Context>(),
                    log = diagnostics.log,
                )
            recents.use(key, blobcat)
            assertEquals(listOf(blobcat), recents.observe(key).first())
        }

    /** A store of this test's file; a test makes only one, as a file has one DataStore. */
    private fun TestScope.dataStore(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "recent-emojis.preferences_pb")
        }

    /** The recent emoji kept in a file of this test. */
    private fun TestScope.recents(): RecentEmojis =
        DataStoreRecentEmojis(dataStore = dataStore(), log = diagnostics.log)
}
