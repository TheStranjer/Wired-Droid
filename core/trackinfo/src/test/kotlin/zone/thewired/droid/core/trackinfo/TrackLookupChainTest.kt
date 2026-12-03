package zone.thewired.droid.core.trackinfo

import io.ktor.http.Url
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals

/** How [TrackLookupChain] picks and orders its lookups. */
class TrackLookupChainTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The names of the lookups called, in order. */
    private val calls = mutableListOf<String>()

    @Test
    fun `the first lookup that finds wins`() =
        runTest {
            val chain = chain(fake("second", 2, found("second")), fake("first", 1, found("first")))

            assertEquals(found("first"), chain.lookup(" $LINK "))
            assertEquals(listOf("first"), calls)
        }

    @Test
    fun `a failure is kept when nothing finds the link`() =
        runTest {
            val failed = LookupResult.Failed("broken")
            val chain = chain(fake("a", 1, failed), fake("b", 2, LookupResult.NotHandled))

            assertEquals<LookupResult>(failed, chain.lookup(LINK))
            assertEquals(listOf("a", "b"), calls)
        }

    @Test
    fun `a later lookup can find what an earlier one failed`() =
        runTest {
            val chain = chain(fake("a", 1, LookupResult.Failed("broken")), fake("b", 2, found("b")))

            assertEquals(found("b"), chain.lookup("HTTP://music.example/track"))
        }

    @Test
    fun `lookups that do not handle the link are skipped`() =
        runTest {
            val chain = chain(fake(name = "a", priority = 1, result = found("a"), isHandling = false))

            assertEquals<LookupResult>(LookupResult.NotHandled, chain.lookup(LINK))
            assertEquals(emptyList<String>(), calls)
        }

    @Test
    fun `text that is not a web link is not handled`() =
        runTest {
            val chain = chain(fake("a", 1, found("a")))

            listOf("not a link", "ftp://x.example/a", "", "https://").forEach { text ->
                assertEquals<LookupResult>(LookupResult.NotHandled, chain.lookup(text), "lookup of <$text>")
            }
            assertEquals(emptyList<String>(), calls)
        }

    @Test
    fun `ties are ordered by name`() =
        runTest {
            val chain =
                chain(
                    fake("b", 1, LookupResult.NotHandled),
                    fake("c", 1, LookupResult.NotHandled),
                    fake("a", 1, LookupResult.NotHandled),
                )

            assertEquals<LookupResult>(LookupResult.NotHandled, chain.lookup(LINK))
            assertEquals(listOf("a", "b", "c"), calls)
        }

    /** A chain of [lookups] that writes to the test's trace. */
    private fun chain(vararg lookups: TrackLookup): TrackLookupChain =
        TrackLookupChain(lookups.toSet(), diagnostics.log)

    /** A found result naming [source]. */
    private fun found(source: String): LookupResult =
        LookupResult.Found(TrackGuess(title = "Duvet", externalLink = LINK, source = source))

    /** A lookup called [name] that answers [result]. */
    private fun fake(
        name: String,
        priority: Int,
        result: LookupResult,
        isHandling: Boolean = true,
    ): TrackLookup = FakeLookup(name = name, priority = priority, result = result, isHandling = isHandling)

    /** A lookup with a fixed answer that notes each call. */
    private inner class FakeLookup(
        override val name: String,
        override val priority: Int,
        private val result: LookupResult,
        private val isHandling: Boolean,
    ) : TrackLookup {
        override fun handles(url: Url): Boolean = isHandling

        override suspend fun lookup(url: Url): LookupResult {
            calls += name
            return result
        }
    }

    private companion object {
        const val LINK = "https://music.example/track"
    }
}
