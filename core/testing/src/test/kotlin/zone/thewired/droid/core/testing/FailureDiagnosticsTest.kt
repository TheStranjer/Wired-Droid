package zone.thewired.droid.core.testing

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.runner.Description
import org.junit.runners.model.Statement
import zone.thewired.droid.core.logging.LogBuffer
import zone.thewired.droid.core.logging.LogLevel
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.util.concurrent.CountDownLatch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** By name: the `Charset` overloads of the streams need a newer Android than the minimum. */
private const val UTF_8 = "UTF-8"

class FailureDiagnosticsTest {
    private class FakeClock(
        var current: Instant = Instant.parse("2026-01-02T03:04:05Z"),
    ) : Clock {
        override fun now(): Instant = current
    }

    private val bytes = ByteArrayOutputStream()
    private val out = PrintStream(bytes, true, UTF_8)
    private val clock = FakeClock()
    private val description = Description.createTestDescription("zone.Example", "loads the timeline")

    private fun printed(): String = bytes.toString(UTF_8)

    private fun FailureDiagnostics.run(body: () -> Unit) {
        val statement =
            object : Statement() {
                override fun evaluate() = body()
            }
        apply(statement, description).evaluate()
    }

    private fun FailureDiagnostics.fail(body: () -> Unit = {}) {
        assertFailsWith<AssertionError> {
            run {
                body()
                throw AssertionError("no post showed up")
            }
        }
    }

    @Test
    fun `prints nothing when the test passes`() {
        val rule = FailureDiagnostics(out = out, clock = clock)
        rule.run { rule.log.log(LogLevel.Debug, "timeline", "load requested") }

        assertEquals("", printed())
    }

    @Test
    fun `prints the trace timed from the start of the test when it fails`() {
        val rule = FailureDiagnostics(out = out, clock = clock)
        rule.fail {
            clock.current += 12.milliseconds
            rule.log.log(LogLevel.Debug, "timeline", "load requested")
            clock.current += 1_500.milliseconds
            rule.log.log(LogLevel.Warn, "paging", "no answer")
        }

        val report = printed()
        assertTrue(report.startsWith("==== diagnostics: loads the timeline(zone.Example)\n"), report)
        assertTrue("-- trace (seconds since the test started)\n" in report, report)
        assertTrue("+0.012s DEBUG timeline: load requested\n+1.512s WARN paging: no answer\n" in report, report)
        assertTrue(report.endsWith("==== end of diagnostics\n"), report)
    }

    @Test
    fun `merges a followed buffer into the trace in time order`() {
        val rule = FailureDiagnostics(out = out, clock = clock)
        val app = LogBuffer(capacity = 10, clock = clock)
        rule.follow(app)
        rule.fail {
            clock.current += 1.milliseconds
            app.log(LogLevel.Info, "api", "GET /timeline")
            clock.current += 1.milliseconds
            rule.log.log(LogLevel.Debug, "timeline", "page arrived")
        }

        assertTrue("+0.001s INFO api: GET /timeline\n+0.002s DEBUG timeline: page arrived\n" in printed(), printed())
    }

    @Test
    fun `says so when nothing was traced`() {
        FailureDiagnostics(out = out, clock = clock).fail()

        assertTrue("-- trace (seconds since the test started)\n(nothing)\n" in printed(), printed())
    }

    @Test
    fun `adds the sections a wrapping rule asks for`() {
        val rule = FailureDiagnostics(out = out, clock = clock)
        rule.section("screen") { "Node #1 Text = '[hello]'" }
        rule.fail()

        assertTrue("-- screen\nNode #1 Text = '[hello]'\n" in printed(), printed())
    }

    @Test
    fun `shows where a live coroutine is suspended`() =
        runTest {
            val rule = FailureDiagnostics(out = out, clock = clock)
            val posts = CompletableDeferred<Unit>()
            rule.fail {
                launch(CoroutineName("waits-for-posts")) { posts.await() }
                testScheduler.runCurrent()
            }
            posts.complete(Unit)

            assertTrue("-- coroutines\n" in printed(), printed())
            assertTrue("""Coroutine "waits-for-posts#""" in printed(), printed())
            assertTrue("FailureDiagnosticsTest" in printed(), printed())
        }

    @Test
    fun `says why when the coroutine probes cannot be reached`() {
        val nowhere = object : ClassLoader(null) {}
        val rule = FailureDiagnostics(out = out, clock = clock, coroutines = CoroutineDump(loader = nowhere))
        rule.fail()

        assertTrue("-- coroutines\n(no coroutine dump: kotlinx.coroutines.debug.DebugProbes)\n" in printed(), printed())
    }

    @Test
    fun `shows the stack of another thread running project code and names the rest`() {
        val release = CountDownLatch(1)
        val started = CountDownLatch(1)
        val worker =
            Thread({
                started.countDown()
                release.await()
            }, "timeline-worker")
        worker.start()
        started.await()
        FailureDiagnostics(out = out, clock = clock).fail()
        release.countDown()
        worker.join()

        assertTrue("-- threads\n" in printed(), printed())
        assertTrue(""""timeline-worker" WAITING""" in printed(), printed())
        assertTrue("FailureDiagnosticsTest" in printed().substringAfter(""""timeline-worker""""), printed())
        assertTrue("(other threads: " in printed(), printed())
        assertTrue(""""${Thread.currentThread().name}"""" !in printed(), printed())
    }
}
