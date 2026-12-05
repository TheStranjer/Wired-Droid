package zone.thewired.droid.core.data.timeline

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class HandledMarkersTest {
    private val key = SampleData.accountKey()
    private val other = key.copy(userId = "2")

    @Test
    fun `keeps the last version dealt with for each account`() =
        runTest {
            val handled = HandledMarkersModule.handledMarkers(ApplicationProvider.getApplicationContext<Context>())
            assertNull(handled.version(key))
            handled.save(account = key, version = 3)
            handled.save(account = key, version = 4)
            handled.save(account = other, version = 1)
            assertEquals(4L, handled.version(key))
            assertEquals(1L, handled.version(other))
        }
}
