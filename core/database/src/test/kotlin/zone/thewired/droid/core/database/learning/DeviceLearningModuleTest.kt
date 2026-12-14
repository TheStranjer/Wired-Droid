package zone.thewired.droid.core.database.learning

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests what the learning database's Hilt module builds. */
@RunWith(AndroidJUnit4::class)
class DeviceLearningModuleTest {
    /** Explains a failure. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `provides a database whose dao keeps a row`() =
        runTest {
            val database =
                DeviceLearningModule.deviceLearningDatabase(
                    ApplicationProvider.getApplicationContext<Context>(),
                )
            val dao = DeviceLearningModule.deviceImpressionDao(database)
            val row =
                DeviceImpressionEntity(
                    account = "a",
                    postId = "1",
                    servedAtMillis = 1,
                    features = "[]",
                    schema = 1,
                    serverScore = 0.5,
                    isExploration = true,
                )
            dao.insertServed(listOf(row))
            assertEquals(listOf(row), dao.rowsSince("a", 0))
            database.close()
        }
}
