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
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * [PageLookup] against a mock engine. The requests run in `runBlocking`: the engine answers on its own
 * thread, and virtual time would skip past the request timeout while it does.
 */
class PageLookupTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `handles every link`() {
        val lookup = lookup()

        assertTrue(lookup.handles(Url("https://example.com/x")))
        assertTrue(lookup.priority > YouTubeLookup(mockHttpClient(emptyMap()), diagnostics.log).priority)
    }

    @Test
    fun `reads a stated recording`() {
        val link = "https://music.example.com/track/sweden"
        val routes = mapOf(link to Fixtures.read("lookup/bandcamp-track.html"))

        val result = resolve(routes, link)

        val guess =
            TrackGuess(
                title = "Sweden",
                artist = "C418",
                album = "Minecraft - Volume Alpha",
                lengthMillis = 215_000,
                externalLink = link,
                isArtistGuessed = false,
                source = "page",
            )
        assertEquals<LookupResult>(LookupResult.Found(guess), result)
    }

    @Test
    fun `asks the oEmbed answer when there is no recording`() {
        val result = resolveOEmbed("""{"title":"bôa - Duvet (live)","author_name":"Some Uploader"}""")

        assertEquals<LookupResult>(found(title = "Duvet (live)", artist = "bôa"), result)
    }

    @Test
    fun `falls back to the uploader when the oEmbed title does not split`() {
        val result = resolveOEmbed("""{"title":"Duvet","author_name":"bôa"}""")

        assertEquals<LookupResult>(found(title = "Duvet", artist = "bôa"), result)
    }

    @Test
    fun `leaves the artist unknown when the oEmbed answer names no uploader`() {
        val result = resolveOEmbed("""{"title":"Duvet"}""")

        assertEquals<LookupResult>(found(title = "Duvet", artist = null), result)
    }

    @Test
    fun `falls back to Open Graph when oEmbed fails`() {
        val link = "https://spotify.link/abc"

        val result = resolve(mapOf(link to Fixtures.read("lookup/page-song.html")), link)

        val guess =
            TrackGuess(
                title = "Never Gonna Give You Up",
                artist = null,
                lengthMillis = 214_000,
                externalLink = link,
                isArtistGuessed = false,
                source = "page",
            )
        assertEquals<LookupResult>(LookupResult.Found(guess), result)
    }

    @Test
    fun `splits an Open Graph title that names an artist`() {
        val html = """<meta property="og:title" content="Daft Punk - Digital Love">"""

        val result = resolve(mapOf(PAGE to html), PAGE)

        assertEquals<LookupResult>(found(title = "Digital Love", artist = "Daft Punk"), result)
    }

    @Test
    fun `does not ask an oEmbed address that is not a web address`() {
        val addresses = listOf("/oembed?url=1", "mailto:someone@example.com", "https://[")

        addresses.forEach { address ->
            val html = oEmbedPage(address) + """<meta property="og:title" content="Daft Punk - Digital Love">"""

            val result = resolve(mapOf(PAGE to html), PAGE)

            assertEquals<LookupResult>(found(title = "Digital Love", artist = "Daft Punk"), result, address)
        }
    }

    @Test
    fun `finds nothing on a page about something else`() {
        val article = """<meta property="og:title" content="Quarterly report">"""

        assertIs<LookupResult.Failed>(resolve(mapOf(PAGE to article), PAGE))
        assertIs<LookupResult.Failed>(resolve(mapOf(PAGE to "<html></html>"), PAGE))
        assertIs<LookupResult.Failed>(resolve(emptyMap(), PAGE))
    }

    @Test
    fun `an oEmbed answer without a title falls through`() {
        assertIs<LookupResult.Failed>(resolveOEmbed("""{"title":""}"""))
    }

    /** A lookup whose client answers from [routes] and which writes to the test's trace. */
    private fun lookup(routes: Map<String, String> = emptyMap()): PageLookup =
        PageLookup(mockHttpClient(routes), diagnostics.log)

    /** What the lookup makes of [link] when the web answers from [routes]. */
    private fun resolve(
        routes: Map<String, String>,
        link: String,
    ): LookupResult = runBlocking { lookup(routes).lookup(Url(link)) }

    /** What the lookup makes of a page that only names an oEmbed answer, which is [answer]. */
    private fun resolveOEmbed(answer: String): LookupResult =
        resolve(mapOf(PAGE to oEmbedPage(OEMBED), OEMBED to answer), PAGE)

    /** A page that names [address] as its oEmbed answer. */
    private fun oEmbedPage(address: String): String =
        """<link rel="alternate" type="application/json+oembed" href="$address">"""

    /** The guess expected for [PAGE] when its artist is not stated as music data. */
    private fun found(
        title: String,
        artist: String?,
    ): LookupResult {
        val guess =
            TrackGuess(
                title = title,
                artist = artist,
                externalLink = PAGE,
                isArtistGuessed = true,
                source = "page",
            )
        return LookupResult.Found(guess)
    }

    private companion object {
        const val PAGE = "https://video.example.com/w/1"
        const val OEMBED = "https://video.example.com/oembed?url=1"
    }
}
