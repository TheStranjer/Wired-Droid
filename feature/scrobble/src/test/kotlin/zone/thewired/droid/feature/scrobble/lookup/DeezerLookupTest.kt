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
 * [DeezerLookup] against a mock engine. The requests run in `runBlocking`: the engine answers on its own
 * thread, and virtual time would skip past the request timeout while it does.
 */
class DeezerLookupTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `handles track links with and without a language`() {
        val links =
            listOf(
                "https://www.deezer.com/track/3135556",
                "https://www.deezer.com/en/track/3135556?utm=x",
                "https://deezer.com/track/1",
            )
        val lookup = lookup()

        links.forEach { assertTrue(lookup.handles(Url(it)), it) }
    }

    @Test
    fun `does not handle albums, short links or other hosts`() {
        val links =
            listOf(
                "https://www.deezer.com/album/302127",
                "https://deezer.page.link/abc",
                "https://www.deezer.com/track/abc",
                "https://www.deezer.com/track",
                "https://example.com/track/1",
            )
        val lookup = lookup()

        links.forEach { assertFalse(lookup.handles(Url(it)), it) }
    }

    @Test
    fun `maps a recorded track`() {
        val result = resolve(lookup(mapOf(API to Fixtures.read("lookup/deezer-track.json"))))

        val guess =
            TrackGuess(
                title = "Harder, Better, Faster, Stronger",
                artist = "Daft Punk",
                album = "Discovery",
                lengthMillis = 226_000,
                externalLink = "https://www.deezer.com/track/3135556",
                source = "deezer",
            )
        assertEquals<LookupResult>(LookupResult.Found(guess), result)
    }

    @Test
    fun `an error answer fails`() {
        assertIs<LookupResult.Failed>(resolve(lookup(mapOf(API to Fixtures.read("lookup/deezer-error.json")))))
        assertIs<LookupResult.Failed>(resolve(lookup()))
    }

    @Test
    fun `an unreadable or titleless answer fails`() {
        listOf("nope", """{"title":""}""").forEach { body ->
            assertIs<LookupResult.Failed>(resolve(lookup(mapOf(API to body))), body)
        }
    }

    @Test
    fun `an error without a code still fails`() {
        assertIs<LookupResult.Failed>(resolve(lookup(mapOf(API to """{"title":"X","error":{}}"""))))
    }

    @Test
    fun `a track without artist, album, length or link keeps what it has`() {
        val result = resolve(lookup(mapOf(API to """{"title":"X"}""")))

        val guess = TrackGuess(title = "X", externalLink = "https://www.deezer.com/track/3135556", source = "deezer")
        assertEquals<LookupResult>(LookupResult.Found(guess), result)
    }

    @Test
    fun `does not handle a link without a track id when asked anyway`() {
        val result = runBlocking { lookup().lookup(Url("https://www.deezer.com/album/302127")) }

        assertEquals<LookupResult>(LookupResult.NotHandled, result)
    }

    /** A lookup whose client answers from [routes] and which writes to the test's trace. */
    private fun lookup(routes: Map<String, String> = emptyMap()): DeezerLookup =
        DeezerLookup(mockHttpClient(routes), diagnostics.log)

    /** What [lookup] makes of the usual track link. */
    private fun resolve(lookup: DeezerLookup): LookupResult =
        runBlocking { lookup.lookup(Url("https://www.deezer.com/track/3135556")) }

    private companion object {
        const val API = "https://api.deezer.com/track/3135556"
    }
}
