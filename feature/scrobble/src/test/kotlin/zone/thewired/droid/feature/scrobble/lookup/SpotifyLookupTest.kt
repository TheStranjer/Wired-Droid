package zone.thewired.droid.feature.scrobble.lookup

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.core.testing.mockHttpClient
import zone.thewired.droid.core.trackinfo.LookupResult
import zone.thewired.droid.core.trackinfo.PageMetadata
import zone.thewired.droid.core.trackinfo.TrackGuess
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [SpotifyLookup] against a mock engine. The requests run in `runBlocking`: the engine answers on its own
 * thread, and virtual time would skip past the request timeout while it does.
 */
class SpotifyLookupTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `handles track links`() {
        val links =
            listOf(
                TRACK,
                "$TRACK?si=abc",
                "https://open.spotify.com/intl-de/track/4cOdK2wGLETKBW3PvgPWqT",
            )
        val lookup = lookup()

        links.forEach { assertTrue(lookup.handles(Url(it)), it) }
    }

    @Test
    fun `does not handle albums, playlists, short links or bad ids`() {
        val links =
            listOf(
                "https://open.spotify.com/album/5Z9iiGl2FcIfa3BMiv6OIw",
                "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M",
                "https://spotify.link/abc",
                "https://open.spotify.com/track/short",
                "https://example.com/track/4cOdK2wGLETKBW3PvgPWqT",
            )
        val lookup = lookup()

        links.forEach { assertFalse(lookup.handles(Url(it)), it) }
    }

    @Test
    fun `maps a recorded track page`() {
        val lookup = lookup(mapOf(TRACK to Fixtures.read("lookup/spotify-track.html")))

        val result = resolve(lookup = lookup, link = "$TRACK?si=abc")

        val guess =
            TrackGuess(
                title = "Never Gonna Give You Up",
                artist = "Rick Astley",
                album = "Whenever You Need Somebody",
                lengthMillis = 214_000,
                externalLink = TRACK,
                source = "spotify",
            )
        assertEquals<LookupResult>(LookupResult.Found(guess), result)
    }

    @Test
    fun `leaves the album out when the description is not a song's`() {
        val single =
            PageMetadata.parse(
                """<meta property="og:title" content="T">""" +
                    """<meta property="og:description" content="Rick Astley · Single · 1987">""",
            )
        val bare = PageMetadata.parse("""<meta property="og:title" content="T">""")

        val guess = spotifyGuess(page = single, link = "L")
        val bareGuess = spotifyGuess(page = bare, link = "L")

        assertEquals(TrackGuess(title = "T", artist = "Rick Astley", externalLink = "L", source = "spotify"), guess)
        assertNull(bareGuess?.artist)
        assertNull(bareGuess?.lengthMillis)
        assertEquals(TrackGuess(title = "T", externalLink = "L", source = "spotify"), bareGuess)
    }

    @Test
    fun `fails without a page or a title`() {
        assertIs<LookupResult.Failed>(resolve(lookup()))
        listOf("<html></html>", """<meta property="og:title" content=" ">""").forEach { body ->
            assertIs<LookupResult.Failed>(resolve(lookup(mapOf(TRACK to body))), body)
        }
    }

    @Test
    fun `asks for the page in English`() {
        val languages = mutableListOf<String?>()
        val http =
            HttpClient(
                MockEngine { request ->
                    languages += request.headers[HttpHeaders.AcceptLanguage]
                    respond("")
                },
            )

        assertIs<LookupResult.Failed>(resolve(SpotifyLookup(http, diagnostics.log)))

        assertEquals(listOf<String?>("en"), languages)
    }

    @Test
    fun `does not handle a link without a track id when asked anyway`() {
        val result = resolve(lookup = lookup(), link = "https://open.spotify.com/album/5Z9iiGl2FcIfa3BMiv6OIw")

        assertEquals<LookupResult>(LookupResult.NotHandled, result)
    }

    /** A lookup whose client answers from [routes] and which writes to the test's trace. */
    private fun lookup(routes: Map<String, String> = emptyMap()): SpotifyLookup =
        SpotifyLookup(mockHttpClient(routes), diagnostics.log)

    /** What [lookup] makes of [link]. */
    private fun resolve(
        lookup: SpotifyLookup,
        link: String = TRACK,
    ): LookupResult = runBlocking { lookup.lookup(Url(link)) }

    private companion object {
        const val TRACK = "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT"
    }
}
