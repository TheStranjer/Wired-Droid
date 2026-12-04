package zone.thewired.droid.feature.scrobble.lookup

import io.ktor.http.Url
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.core.testing.mockHttpClient
import zone.thewired.droid.core.trackinfo.LookupResult
import zone.thewired.droid.core.trackinfo.TrackGuess
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * [BandcampLookup] against a mock engine. The requests run in `runBlocking`: the engine answers on its own
 * thread, and virtual time would skip past the request timeout while it does.
 */
class BandcampLookupTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `handles track pages`() {
        val lookup = lookup()

        listOf(TRACK, "$TRACK?from=search").forEach { assertTrue(lookup.handles(Url(it)), it) }
    }

    @Test
    fun `does not handle albums, artist pages or other hosts`() {
        val links =
            listOf(
                "https://c418.bandcamp.com/album/minecraft-volume-alpha",
                "https://c418.bandcamp.com/",
                "https://c418.bandcamp.com/track/",
                "https://bandcamp.com/track/x",
                "https://example.com/track/x",
            )
        val lookup = lookup()

        links.forEach { assertFalse(lookup.handles(Url(it)), it) }
    }

    @Test
    fun `maps a recorded track page`() {
        val routes = mapOf(TRACK to Fixtures.read("lookup/bandcamp-track.html"))

        val result = resolve(lookup(routes))

        val guess =
            TrackGuess(
                title = "Sweden",
                artist = "C418",
                album = "Minecraft - Volume Alpha",
                lengthMillis = 215_000,
                externalLink = TRACK,
                source = "bandcamp",
            )
        assertEquals<LookupResult>(LookupResult.Found(guess), result)
    }

    @Test
    fun `fails without a page or a recording`() {
        assertIs<LookupResult.Failed>(resolve(lookup()))
        assertIs<LookupResult.Failed>(resolve(lookup(mapOf(TRACK to "<html></html>"))))
    }

    /** A lookup whose client answers from [routes] and which writes to the test's trace. */
    private fun lookup(routes: Map<String, String> = emptyMap()): BandcampLookup =
        BandcampLookup(mockHttpClient(routes), diagnostics.log)

    /** What [lookup] makes of the track link as pasted from a search. */
    private fun resolve(lookup: BandcampLookup): LookupResult = runBlocking { lookup.lookup(Url("$TRACK?from=search")) }

    private companion object {
        const val TRACK = "https://c418.bandcamp.com/track/sweden"
    }
}
