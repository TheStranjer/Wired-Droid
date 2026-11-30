package zone.thewired.droid.core.testing

/** How many frames of each thread's stack the dump shows, from the top. */
private const val FRAMES_PER_THREAD = 12

/** Where this project's own classes live. */
private const val PROJECT_PACKAGE = "zone.thewired."

/**
 * The stack of every other thread that is running this project's code, top
 * frames first, then the names of the rest. The calling thread is left out: it
 * is writing the report, and the failure's own stack trace already says where
 * the test was.
 */
internal fun threadDump(): String {
    val current = Thread.currentThread()
    val (ours, others) =
        Thread
            .getAllStackTraces()
            .entries
            .filter { (thread, _) -> thread != current }
            .sortedBy { (thread, _) -> thread.name }
            .partition { (_, frames) -> frames.any { it.className.startsWith(PROJECT_PACKAGE) } }
    val stacks =
        ours.map { (thread, frames) ->
            val header = """"${thread.name}" ${thread.state}"""
            val top = frames.take(FRAMES_PER_THREAD).joinToString(separator = "\n") { "\tat $it" }
            "$header\n$top"
        }
    val rest = others.joinToString(separator = ", ") { (thread, _) -> thread.name }
    return (stacks + listOf("(other threads: ${rest.ifEmpty { "none" }})")).joinToString(separator = "\n\n")
}
