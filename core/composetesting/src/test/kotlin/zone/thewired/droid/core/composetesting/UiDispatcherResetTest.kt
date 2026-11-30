package zone.thewired.droid.core.composetesting

import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineDispatcher
import org.junit.runner.RunWith
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@RunWith(AndroidJUnit4::class)
class UiDispatcherResetTest {
    private val dispatcher = checkNotNull(AndroidUiDispatcher.Main[ContinuationInterceptor]) as CoroutineDispatcher

    private fun field(name: String) = dispatcher.javaClass.getDeclaredField(name).apply { isAccessible = true }

    private fun queued(name: String) = (field(name).get(dispatcher) as Collection<*>).size

    @Test
    fun `puts a dispatcher a finished test left scheduled back to idle and drops its tasks`() {
        field("scheduledTrampolineDispatch").setBoolean(dispatcher, true)
        field("scheduledFrameDispatch").setBoolean(dispatcher, true)
        dispatcher.dispatch(EmptyCoroutineContext, Runnable {})
        assertEquals(1, queued("toRunTrampolined"))

        UiDispatcherReset.reset()

        assertFalse(field("scheduledTrampolineDispatch").getBoolean(dispatcher))
        assertFalse(field("scheduledFrameDispatch").getBoolean(dispatcher))
        assertEquals(0, queued("toRunTrampolined"))
        assertEquals(0, queued("toRunOnFrame"))
    }
}
