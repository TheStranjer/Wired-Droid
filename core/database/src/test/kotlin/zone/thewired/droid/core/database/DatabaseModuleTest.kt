package zone.thewired.droid.core.database

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class DatabaseModuleTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `provides a database whose dao round-trips a post`() =
        runTest {
            val database = DatabaseModule.database(ApplicationProvider.getApplicationContext<Context>())
            val dao = DatabaseModule.timelineDao(database)
            val post =
                TimelinePostEntity(account = "a", timeline = "home", postId = "1", position = 0, payload = "payload")
            dao.insertPosts(listOf(post))
            assertEquals(listOf(post), dao.posts(account = "a", timeline = "home", limit = 10, offset = 0))
            database.close()
        }

    @Test
    fun `provides a dao that round-trips a seen post`() =
        runTest {
            val database = DatabaseModule.database(ApplicationProvider.getApplicationContext<Context>())
            val dao = DatabaseModule.seenPostDao(database)
            dao.record(account = "a", postId = "1", nowMillis = 10, dwellMillis = 100)
            val row = SeenPostEntity(account = "a", postId = "1", firstSeenAtMillis = 10, dwellMillis = 100)
            assertEquals(listOf(row), dao.seenSince("a", 0))
            database.close()
        }
}
