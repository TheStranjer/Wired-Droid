package zone.thewired.droid.core.testing

import kotlin.test.Test
import kotlin.test.assertEquals

class CoroutineDumpTest {
    private val header = "Coroutines dump 2026/11/29 21:56:02"
    private val snapshots =
        listOf(
            """Coroutine "coroutine#4":StandaloneCoroutine{Active}@4835c94a, state: SUSPENDED""",
            "\tat androidx.compose.ui.platform.GlobalSnapshotManager.invokeSuspend(Manager.kt:64)",
        )
    private val bounds =
        listOf(
            """Coroutine "coroutine#5":StandaloneCoroutine{Active}@669b748e, state: SUSPENDED""",
            "\tat androidx.compose.ui.platform.Delegate.boundsUpdatesEventLoop(Delegate.kt:2487)",
        )
    private val wrapper =
        listOf(
            """Coroutine "coroutine#6":BlockingCoroutine{Active}@570bbe29, state: SUSPENDED""",
            "\tat kotlinx.coroutines.test.TestBuildersKt__TestBuildersKt.invokeSuspend(TestBuilders.kt:358)",
        )
    private val dumper =
        listOf(
            "Coroutine TestScope[test started], state: RUNNING",
            "\tat kotlinx.coroutines.debug.internal.DebugProbesImpl.dumpCoroutines(DebugProbesImpl.kt:266)",
        )
    private val load =
        listOf(
            """Coroutine "load#9":StandaloneCoroutine{Active}@47440c56, state: SUSPENDED""",
            "\tat zone.thewired.droid.feature.timeline.TimelineViewModel.load(TimelineViewModel.kt:30)",
            "\tat kotlinx.coroutines.test.TestBuildersKt__TestBuildersKt.invokeSuspend(TestBuilders.kt:300)",
        )

    private val paging =
        listOf(
            """Coroutine "coroutine#20":ProducerCoroutine{Active}@20, state: SUSPENDED""",
            "\tat androidx.paging.PageFetcher.invokeSuspend(PageFetcher.kt:234)",
        )
    private val flow =
        listOf(
            """Coroutine "coroutine#21":ProducerCoroutine{Active}@21, state: SUSPENDED""",
            "\tat kotlinx.coroutines.flow.StateFlowImpl.collect(StateFlow.kt:406)",
        )
    private val morePaging =
        listOf(
            """Coroutine "coroutine#22":ProducerCoroutine{Active}@22, state: SUSPENDED""",
            "\tat androidx.paging.SimpleChannelFlowKt.invokeSuspend(Simple.kt:62)",
        )

    private fun dumpOf(vararg coroutines: List<String>): String =
        (listOf(listOf(header)) + coroutines.toList()).joinToString(separator = "\n\n") { it.joinToString("\n") }

    @Test
    fun `drops the header and the idle loops of Compose`() {
        assertEquals(load.joinToString("\n"), CoroutineDump.summarize(dumpOf(snapshots, load, bounds)))
    }

    @Test
    fun `drops the runTest wrapper and the coroutine writing the dump`() {
        assertEquals(load.joinToString("\n"), CoroutineDump.summarize(dumpOf(wrapper, dumper, load)))
    }

    @Test
    fun `counts the coroutines suspended only inside libraries by library`() {
        assertEquals(
            load.joinToString("\n") +
                "\n\n(and 3 more suspended inside libraries: androidx.paging ×2, kotlinx.coroutines.flow ×1)",
            CoroutineDump.summarize(dumpOf(paging, load, flow, morePaging)),
        )
    }

    @Test
    fun `shows the library coroutines when none is in project code`() {
        val expected =
            List(8) { paging.joinToString("\n") } + "(and 2 more suspended inside libraries: androidx.paging ×2)"

        assertEquals(expected.joinToString("\n\n"), CoroutineDump.summarize(dumpOf(*Array(10) { paging })))
    }

    @Test
    fun `says so when only idle loops are alive`() {
        assertEquals("(no live coroutines)", CoroutineDump.summarize(dumpOf(snapshots, wrapper)))
    }
}
