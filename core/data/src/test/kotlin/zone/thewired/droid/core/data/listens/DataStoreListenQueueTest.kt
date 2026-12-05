package zone.thewired.droid.core.data.listens

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import zone.thewired.droid.core.data.listens.ListenDoubles.draft
import zone.thewired.droid.core.data.listens.ListenDoubles.listen
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DataStoreListenQueueTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.openStore(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "listens.preferences_pb") }

    private fun TestScope.openQueue() = DataStoreListenQueue(openStore())

    private suspend fun ListenQueue.ids(): List<String> = listens.first().map { it.id }

    @Test
    fun `states its limit on its constants object`() {
        // Using the object itself runs its initialiser, which reading an inlined constant never does.
        val constants = ListenQueue
        assertEquals(200, constants.MAX_LISTENS)
    }

    @Test
    fun `keeps a listen with every field`() =
        runTest {
            val queue = openQueue()
            val kept = listen(isConfirmed = true)
            queue.add(kept)
            assertEquals(listOf(kept), queue.listens.first())
        }

    @Test
    fun `keeps the source and who sends it`() =
        runTest {
            val queue = openQueue()
            val kept = listen().copy(draft = draft.copy(source = "Spotify"), namedFor = setOf("a"))
            queue.add(kept)
            assertEquals(listOf(kept), queue.listens.first())
        }

    @Test
    fun `replaces a listen with the same id`() =
        runTest {
            val queue = openQueue()
            queue.add(listen())
            val second = listen().copy(player = "other")
            queue.add(second)
            assertEquals(listOf(second), queue.listens.first())
        }

    @Test
    fun `keeps only the newest 200`() =
        runTest {
            val queue = openQueue()
            repeat(ListenQueue.MAX_LISTENS + 1) { queue.add(listen(id = "$it")) }
            assertEquals((1..ListenQueue.MAX_LISTENS).map { "$it" }, queue.ids())
        }

    @Test
    fun `confirms with the edited draft`() =
        runTest {
            val queue = openQueue()
            queue.add(listen(id = "1"))
            queue.add(listen(id = "2"))
            val edited = draft.copy(title = "x")
            queue.confirm("1", edited)
            val expected = listOf(listen(id = "1", isConfirmed = true).copy(draft = edited), listen(id = "2"))
            assertEquals(expected, queue.listens.first())
            queue.confirm("missing", edited)
            assertEquals(expected, queue.listens.first())
        }

    @Test
    fun discards() =
        runTest {
            val queue = openQueue()
            queue.add(listen(id = "1"))
            queue.add(listen(id = "2"))
            queue.discard("1")
            assertEquals(listOf("2"), queue.ids())
        }

    @Test
    fun `forgets an account once posted, and the listen once none is left`() =
        runTest {
            val queue = openQueue()
            queue.add(listen(id = "1", accounts = setOf("a", "b")))
            queue.add(listen(id = "2", accounts = setOf("a")))
            queue.markDone("1", "a")
            assertEquals(listOf(setOf("b"), setOf("a")), queue.listens.first().map { it.accounts })
            queue.markDone("1", "b")
            assertEquals(listOf("2"), queue.ids())
        }

    @Test
    fun `reads broken JSON as empty`() =
        runTest {
            val store = openStore()
            store.edit { it[stringPreferencesKey("listens")] = "{" }
            assertEquals(emptyList(), DataStoreListenQueue(store).listens.first())
        }

    @Test
    fun `reads an older entry with an unknown visibility`() =
        runTest {
            val store = openStore()
            val older = """[{"id":"1","title":"Duvet","visibility":"Secret"}]"""
            store.edit { it[stringPreferencesKey("listens")] = older }
            val expected =
                PendingListen(
                    id = "1",
                    player = "",
                    draft = ScrobbleDraft(title = "Duvet", visibility = Visibility.Public),
                    accounts = emptySet(),
                    isConfirmed = false,
                    queuedAt = Instant.fromEpochMilliseconds(0),
                )
            assertEquals(listOf(expected), DataStoreListenQueue(store).listens.first())
        }
}
