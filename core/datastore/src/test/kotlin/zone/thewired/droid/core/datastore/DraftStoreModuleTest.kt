package zone.thewired.droid.core.datastore

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import zone.thewired.droid.core.model.Visibility
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class DraftStoreModuleTest {
    @Test
    fun `provides a draft store that round-trips a draft`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dataStore = DraftStoreModule.draftPreferences(context)
            val store = DraftStoreModule.draftStore(dataStore)
            val draft =
                StoredDraft(
                    context = "new",
                    text = "hello",
                    spoilerText = "",
                    isSpoilerShown = false,
                    visibility = Visibility.Public,
                    isSensitive = false,
                    isMarkdown = false,
                    media = emptyList(),
                    poll = null,
                    addressed = emptyList(),
                    idempotencyKey = "key",
                    scheduledAt = null,
                    language = null,
                    savedAt = Instant.fromEpochMilliseconds(1L),
                )
            store.save("a", draft)
            assertEquals(draft, store.draft("a", "new"))
        }
}
