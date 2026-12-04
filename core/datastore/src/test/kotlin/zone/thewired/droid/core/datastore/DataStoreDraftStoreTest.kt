package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import zone.thewired.droid.core.model.Visibility
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreDraftStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.openDataStore(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "drafts.preferences_pb") }

    private fun TestScope.openStore() = DataStoreDraftStore(openDataStore())

    private fun draft(
        context: String,
        savedAt: Long = 1_000L,
        text: String = "hello",
    ) = StoredDraft(
        context = context,
        text = text,
        spoilerText = "warning",
        isSpoilerShown = true,
        visibility = Visibility.Direct,
        isSensitive = true,
        isMarkdown = true,
        media =
            listOf(
                StoredDraftMedia(
                    uri = "content://one",
                    mimeType = "image/png",
                    description = "a cat",
                    mediaId = "m1",
                    sentDescription = "a dog",
                ),
                StoredDraftMedia(
                    uri = "content://two",
                    mimeType = "",
                    description = "",
                    mediaId = null,
                    sentDescription = "",
                ),
            ),
        poll = StoredDraftPoll(listOf("yes", "no"), durationSeconds = 300, isMultipleChoice = true),
        addressed = listOf("@a@example.social"),
        idempotencyKey = "key-$context",
        scheduledAt = Instant.fromEpochMilliseconds(5_000L),
        language = "de",
        savedAt = Instant.fromEpochMilliseconds(savedAt),
    )

    @Test
    fun `an empty store has no drafts`() =
        runTest {
            val store = openStore()
            assertEquals(emptyList(), store.drafts("a").first())
            assertNull(store.draft("a", "new"))
        }

    @Test
    fun `a saved draft is read back with every field`() =
        runTest {
            val store = openStore()
            store.save("a", draft("new"))
            assertEquals(draft("new"), store.draft("a", "new"))
        }

    @Test
    fun `a draft without a poll, schedule or language is read back`() =
        runTest {
            val store = openStore()
            val bare = draft("new").copy(media = emptyList(), poll = null, scheduledAt = null, language = null)
            store.save("a", bare)
            assertEquals(bare, store.draft("a", "new"))
        }

    @Test
    fun `saving the same context replaces the draft`() =
        runTest {
            val store = openStore()
            store.save("a", draft("new", text = "first"))
            store.save("a", draft("new", text = "second"))
            assertEquals(listOf(draft("new", text = "second")), store.drafts("a").first())
        }

    @Test
    fun `drafts are listed newest first`() =
        runTest {
            val store = openStore()
            store.save("a", draft("new", savedAt = 1L))
            store.save("a", draft("reply:1", savedAt = 3L))
            store.save("a", draft("quote:2", savedAt = 2L))
            assertEquals(listOf("reply:1", "quote:2", "new"), store.drafts("a").first().map { it.context })
        }

    @Test
    fun `accounts are independent`() =
        runTest {
            val store = openStore()
            store.save("a", draft("new", text = "from a"))
            store.save("b", draft("new", text = "from b"))
            store.delete("b", "new")
            assertEquals("from a", store.draft("a", "new")?.text)
            assertNull(store.draft("b", "new"))
        }

    @Test
    fun `delete removes one draft and keeps the others`() =
        runTest {
            val store = openStore()
            store.save("a", draft("new"))
            store.save("a", draft("reply:1"))
            store.delete("a", "new")
            assertEquals(listOf(draft("reply:1")), store.drafts("a").first())
        }

    @Test
    fun `deleting the last draft leaves the account empty`() =
        runTest {
            val dataStore = openDataStore()
            val store = DataStoreDraftStore(dataStore)
            store.save("a", draft("new"))
            store.delete("a", "new")
            assertEquals(emptyList(), store.drafts("a").first())
            assertNull(dataStore.data.first()[stringPreferencesKey("drafts_a")])
        }

    @Test
    fun `deleting an unknown context changes nothing`() =
        runTest {
            val store = openStore()
            store.save("a", draft("new"))
            store.delete("a", "reply:9")
            assertEquals(listOf(draft("new")), store.drafts("a").first())
        }

    @Test
    fun `a damaged entry reads as no drafts`() =
        runTest {
            val dataStore = openDataStore()
            val store = DataStoreDraftStore(dataStore)
            dataStore.edit { it[stringPreferencesKey("drafts_a")] = "not json" }
            assertEquals(emptyList(), store.drafts("a").first())
            store.save("a", draft("new"))
            assertEquals(listOf(draft("new")), store.drafts("a").first())
        }

    @Test
    fun `an unknown visibility reads as followers only`() =
        runTest {
            val dataStore = openDataStore()
            dataStore.edit { preferences ->
                preferences[stringPreferencesKey("drafts_a")] =
                    """[{"context":"new","visibility":"Secret","idempotencyKey":"k","savedAt":1}]"""
            }
            assertEquals(Visibility.FollowersOnly, DataStoreDraftStore(dataStore).draft("a", "new")?.visibility)
        }

    @Test
    fun `missing and unknown fields take their defaults`() =
        runTest {
            val dataStore = openDataStore()
            val head = """[{"context":"new","visibility":"Public","idempotencyKey":"k","savedAt":1,"later":true"""
            val tail = ""","media":[{"uri":"content://one"}],"poll":{"options":["yes"],"durationSeconds":60}}]"""
            dataStore.edit { preferences -> preferences[stringPreferencesKey("drafts_a")] = "$head$tail" }
            val expected =
                StoredDraft(
                    context = "new",
                    text = "",
                    spoilerText = "",
                    isSpoilerShown = false,
                    visibility = Visibility.Public,
                    isSensitive = false,
                    isMarkdown = false,
                    media =
                        listOf(
                            StoredDraftMedia(
                                uri = "content://one",
                                mimeType = "",
                                description = "",
                                mediaId = null,
                                sentDescription = "",
                            ),
                        ),
                    poll = StoredDraftPoll(listOf("yes"), durationSeconds = 60, isMultipleChoice = false),
                    addressed = emptyList(),
                    idempotencyKey = "k",
                    scheduledAt = null,
                    language = null,
                    savedAt = Instant.fromEpochMilliseconds(1L),
                )
            assertEquals(expected, DataStoreDraftStore(dataStore).draft("a", "new"))
        }

    @Test
    fun `the list follows changes`() =
        runTest {
            val store = openStore()
            val seen = mutableListOf<List<StoredDraft>>()
            backgroundScope.launch { store.drafts("a").toList(seen) }
            runCurrent()
            store.save("a", draft("new"))
            runCurrent()
            store.delete("a", "new")
            runCurrent()
            assertEquals(listOf(emptyList(), listOf(draft("new")), emptyList()), seen)
        }
}
