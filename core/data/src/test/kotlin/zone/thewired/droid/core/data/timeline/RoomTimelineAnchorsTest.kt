package zone.thewired.droid.core.data.timeline

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.database.TimelineCursorEntity
import zone.thewired.droid.core.database.WiredDatabase
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class RoomTimelineAnchorsTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private lateinit var database: WiredDatabase
    private lateinit var anchors: RoomTimelineAnchors
    private val key = SampleData.accountKey()
    private val other = key.copy(userId = "2")

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WiredDatabase::class.java).build()
        anchors = RoomTimelineAnchors(database, diagnostics.log)
    }

    @After
    fun close() {
        database.close()
    }

    private suspend fun saveCursor(
        account: AccountKey = key,
        anchorKey: String? = null,
    ) {
        database.timelineDao().saveCursor(
            TimelineCursorEntity(
                account = account.storageKey,
                timeline = "home",
                next = null,
                nextPosition = 10,
                refreshedAtMillis = 1_000,
                anchorKey = anchorKey,
            ),
        )
    }

    @Test
    fun `round-trips the place through the database`() =
        runTest {
            saveCursor()
            anchors.saveAnchor(key, "home", "p3")
            assertEquals("p3", anchors.anchor(key, "home"))
            anchors.saveAnchor(key, "home", null)
            assertNull(anchors.anchor(key, "home"))
        }

    @Test
    fun `keeps accounts apart`() =
        runTest {
            saveCursor()
            saveCursor(account = other, anchorKey = "p9")
            assertNull(anchors.anchor(key, "home"))
            anchors.saveAnchor(key, "home", "p3")
            assertEquals("p9", anchors.anchor(other, "home"))
        }

    @Test
    fun `leaves breadcrumbs without the key`() =
        runTest {
            saveCursor()
            anchors.saveAnchor(key, "home", "p3")
            assertEquals("p3", anchors.anchor(key, "home"))
            anchors.saveAnchor(key, "home", null)
            assertNull(anchors.anchor(key, "home"))
            val messages = diagnostics.log.entries.map { it.message }
            assertEquals(
                listOf(
                    "saved place of home: a post",
                    "saved place of home: present",
                    "saved place of home: top",
                    "saved place of home: absent",
                ),
                messages,
            )
            assertFalse(messages.any { "p3" in it })
        }
}
