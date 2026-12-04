package zone.thewired.droid.core.data.listens

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class ListenModuleTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `provides an empty queue and a delivery over it`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val queue = ListenModule.listenQueue(ListenModule.listenPreferences(context))
            val delivery = ListenModule.listenDelivery(queue = queue, sessions = { null }, log = diagnostics.log)
            delivery.flush()
            assertEquals(emptyList(), queue.listens.first())
        }
}
