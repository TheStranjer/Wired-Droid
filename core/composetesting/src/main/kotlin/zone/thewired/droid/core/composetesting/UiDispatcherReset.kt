package zone.thewired.droid.core.composetesting

import androidx.compose.ui.platform.AndroidUiDispatcher
import java.lang.reflect.Field
import kotlin.coroutines.ContinuationInterceptor

/**
 * Puts Compose's main UI dispatcher back to idle before a test.
 *
 * `AndroidUiDispatcher.Main` is one object for the whole JVM, and libraries keep
 * hold of it: paging-compose's `LazyPagingItems` delivers every page through it.
 * The dispatcher remembers that it has asked the main looper to run its queue.
 * When a test ends before that happens, Robolectric's reset of the looper drops
 * the request, the dispatcher still believes it is coming, and nothing sent to it
 * runs again: in every later test of that JVM a paged list never shows its items,
 * and waiting for them times out. Clearing the flags and the tasks of the
 * finished tests makes each test start with a working dispatcher.
 *
 * The fields are Compose's own; if a Compose upgrade renames them, every Compose
 * test fails here with `NoSuchFieldException`, naming the field to look for.
 */
internal object UiDispatcherReset {
    /** Clears the dispatcher's scheduled flags and the queues of tasks left by earlier tests. */
    fun reset() {
        val dispatcher = AndroidUiDispatcher.Main[ContinuationInterceptor] ?: return
        val type = dispatcher.javaClass
        val lock = field(type, "lock").get(dispatcher) ?: return
        synchronized(lock) {
            field(type, "scheduledTrampolineDispatch").setBoolean(dispatcher, false)
            field(type, "scheduledFrameDispatch").setBoolean(dispatcher, false)
            (field(type, "toRunTrampolined").get(dispatcher) as MutableCollection<*>).clear()
            (field(type, "toRunOnFrame").get(dispatcher) as MutableCollection<*>).clear()
        }
    }

    /** The private field [name] of [type], made readable and writable. */
    private fun field(
        type: Class<*>,
        name: String,
    ): Field = type.getDeclaredField(name).apply { isAccessible = true }
}
