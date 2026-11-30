package zone.thewired.droid.core.testing

import java.io.ByteArrayOutputStream
import java.io.PrintStream

/**
 * Every live coroutine and the line it is suspended at, from
 * kotlinx-coroutines-debug's probes. The probes are reached through [loader],
 * the JVM's own class loader, by reflection: Robolectric loads kotlinx.coroutines
 * a second time inside its sandbox, but the Kotlin standard library, whose hooks
 * the probes patch, stays outside it, so probes installed from inside the
 * sandbox would never see a coroutine.
 */
internal class CoroutineDump(
    private val loader: ClassLoader = ClassLoader.getSystemClassLoader(),
) {
    /** The installed probes, or why they could not be installed; null until [start]. */
    private var probes: Result<Probes>? = null

    /** Starts tracking coroutines; those created before this are not tracked. */
    fun start() {
        if (probes == null) probes = install()
    }

    /** The coroutines that are alive now, summarized for the report. */
    fun dump(): String =
        (probes ?: install()).fold(
            onSuccess = { summarize(it.dump()) },
            onFailure = { "(no coroutine dump: ${it.message.orEmpty()})" },
        )

    /** Installs the probes. Installing them again only counts another user. */
    private fun install(): Result<Probes> =
        try {
            val type = loader.loadClass(PROBES)
            val instance = type.getField("INSTANCE").get(null)
            type.getMethod("setEnableCreationStackTraces", Boolean::class.javaPrimitiveType).invoke(instance, false)
            type.getMethod("install").invoke(instance)
            Result.success(Probes(type = type, instance = instance))
        } catch (unavailable: ReflectiveOperationException) {
            Result.failure(unavailable)
        }

    /** The `DebugProbes` object, of class [type]. */
    private class Probes(
        private val type: Class<*>,
        private val instance: Any,
    ) {
        /** The probes' dump of every live coroutine. */
        fun dump(): String {
            val bytes = ByteArrayOutputStream()
            PrintStream(bytes, true, UTF_8).use {
                type.getMethod("dumpCoroutines", PrintStream::class.java).invoke(instance, it)
            }
            return bytes.toString(UTF_8)
        }
    }

    /** Where the probes live, and how a dump is cleaned of what every test has. */
    companion object {
        /** The probes' entry point in kotlinx-coroutines-debug. */
        private const val PROBES = "kotlinx.coroutines.debug.DebugProbes"

        /** The dump's encoding, by name: the `Charset` overloads need a newer Android than the minimum. */
        private const val UTF_8 = "UTF-8"

        /**
         * Coroutines alive in every test, which say nothing: Compose's idle loops, the
         * `runTest` wrapper the Compose rule runs each test in (its first frame is
         * `runTest`'s own), and the test's coroutine itself, caught writing this dump.
         */
        private val IDLE_LOOPS =
            Regex(
                """GlobalSnapshotManager|boundsUpdatesEventLoop|DebugProbesImpl\.dumpCoroutines|""" +
                    """^Coroutine [^\n]*\n\s*at kotlinx\.coroutines\.test\.TestBuilders""",
            )

        /** A frame in this project's own code. */
        private const val PROJECT_FRAME = "at zone.thewired."

        /** How many coroutines suspended inside libraries are shown when none is in project code. */
        private const val LIBRARY_COROUTINES = 8

        /** The blank line between two coroutines of the probes' dump. */
        private val BLANK_LINE = Regex("""\n\s*\n""")

        /** The package of a frame's class: the dotted words before the class name. */
        private val FRAME_PACKAGE = Regex("""at ((?:[a-z_][\w]*\.)+)[A-Z]""")

        /**
         * [dump], read for what it says about this test: without its header line and
         * the coroutines every test has, every coroutine suspended in project code in
         * full, and those suspended only inside libraries counted by library. When no
         * coroutine is in project code, the library ones are the clue, so the first
         * of them are shown instead.
         */
        fun summarize(dump: String): String {
            val coroutines =
                dump
                    .split(BLANK_LINE)
                    .map { it.trim() }
                    .filter { it.startsWith("Coroutine ") && !IDLE_LOOPS.containsMatchIn(it) }
            if (coroutines.isEmpty()) return "(no live coroutines)"
            val (ours, libraries) = coroutines.partition { PROJECT_FRAME in it }
            val shownLibraries = if (ours.isEmpty()) LIBRARY_COROUTINES else 0
            val shown = ours + libraries.take(shownLibraries)
            val counted = countByLibrary(libraries.drop(shownLibraries))
            return (shown + listOfNotNull(counted)).joinToString(separator = "\n\n")
        }

        /** A line counting [coroutines] by the library they are suspended in, or null for none. */
        private fun countByLibrary(coroutines: List<String>): String? {
            if (coroutines.isEmpty()) return null
            val counts =
                coroutines
                    .groupingBy { libraryOf(it) }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .joinToString(separator = ", ") { (library, count) -> "$library ×$count" }
            return "(and ${coroutines.size} more suspended inside libraries: $counts)"
        }

        /** The package of the first frame of [coroutine], the library it is suspended in. */
        private fun libraryOf(coroutine: String): String {
            val match = FRAME_PACKAGE.find(coroutine) ?: return "?"
            return match.groupValues[1].trimEnd('.')
        }
    }
}
