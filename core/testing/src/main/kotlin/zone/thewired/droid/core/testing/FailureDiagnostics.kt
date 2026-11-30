package zone.thewired.droid.core.testing

import org.junit.rules.TestWatcher
import org.junit.runner.Description
import zone.thewired.droid.core.logging.LogBuffer
import zone.thewired.droid.core.logging.LogEntry
import java.io.PrintStream
import java.util.Locale
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A JUnit rule that says nothing while a test passes and, when it fails, prints
 * what was going on to [out], so the failure can be fixed from the gate's log
 * alone: the trace the code under test wrote to [log] (and to any buffer the
 * rule [follow]s), each extra [section] a wrapping rule adds, every live
 * coroutine with the line it is suspended at, and the stacks of the threads.
 *
 * Pass [log] wherever the code under test takes a `LogSink`, so its
 * `LogLevel.Debug` breadcrumbs make up the trace. When a test times out waiting
 * for something, the last breadcrumb says how far the work got, and the
 * coroutine dump says where it stopped.
 */
public class FailureDiagnostics internal constructor(
    private val out: PrintStream,
    private val clock: Clock,
    private val coroutines: CoroutineDump,
) : TestWatcher() {
    /** The trace: pass it wherever the code under test takes a `LogSink`. */
    public val log: LogBuffer = LogBuffer(capacity = TRACE_CAPACITY, clock = clock)

    /** Other buffers whose entries join the trace, such as the app's own log in a Hilt test. */
    private val followed = mutableListOf<LogBuffer>()

    /** Extra parts of the report, each a title and what describes it when a test fails. */
    private val sections = mutableListOf<Pair<String, () -> String>>()

    /** When the current test started; the trace shows times relative to it. */
    private var started: Instant = clock.now()

    /** A rule that prints to [out] and times the trace with [clock]. */
    public constructor(
        out: PrintStream = System.err,
        clock: Clock = Clock.System,
    ) : this(out = out, clock = clock, coroutines = CoroutineDump())

    /** Adds the entries of [buffer] to the trace. */
    public fun follow(buffer: LogBuffer) {
        followed += buffer
    }

    /** Adds a part titled [title] to the report, written by [describe] when a test fails. */
    public fun section(
        title: String,
        describe: () -> String,
    ) {
        sections += title to describe
    }

    override fun starting(description: Description) {
        started = clock.now()
        coroutines.start()
    }

    override fun failed(
        failure: Throwable,
        description: Description,
    ) {
        out.print(report(description))
        out.flush()
    }

    /** The whole report for the failed test [description]. */
    private fun report(description: Description): String =
        buildString {
            appendLine("$BEGIN ${description.displayName}")
            part(title = "trace (seconds since the test started)", body = trace())
            sections.forEach { (title, describe) -> part(title = title, body = describe()) }
            part(title = "coroutines", body = coroutines.dump())
            part(title = "threads", body = threadDump())
            appendLine(END)
        }

    /** Appends one part of the report: its [title], then its [body] or a note that it is empty. */
    private fun StringBuilder.part(
        title: String,
        body: String,
    ) {
        appendLine("-- $title")
        appendLine(body.trimEnd().ifEmpty { EMPTY })
    }

    /** Every entry of [log] and the followed buffers, oldest first, one line each. */
    private fun trace(): String =
        (listOf(log) + followed)
            .flatMap { it.entries }
            .sortedBy { it.time }
            .joinToString(separator = "\n") { it.line() }

    /** This entry as `+1.234s DEBUG tag: message`, timed from the start of the test. */
    private fun LogEntry.line(): String {
        val seconds = (time - started).inWholeMilliseconds / MILLIS_PER_SECOND
        return String.format(Locale.ROOT, "%+.3fs %s %s: %s", seconds, level.name.uppercase(), tag, message)
    }

    private companion object {
        /** How many trace entries a test keeps; the newest matter most. */
        const val TRACE_CAPACITY = 200

        /** Milliseconds in a second, for the trace's times. */
        const val MILLIS_PER_SECOND = 1_000.0

        /** The first line of a report; `scripts/test-failures.py` looks for it. */
        const val BEGIN = "==== diagnostics:"

        /** The last line of a report. */
        const val END = "==== end of diagnostics"

        /** What an empty part of the report says. */
        const val EMPTY = "(nothing)"
    }
}
