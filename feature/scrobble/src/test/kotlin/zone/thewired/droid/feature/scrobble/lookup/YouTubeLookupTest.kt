package zone.thewired.droid.feature.scrobble.lookup

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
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
 * [YouTubeLookup] against a mock engine. The requests run in `runBlocking`: the engine answers on its own
 * thread, and virtual time would skip past the request timeout while it does.
 */
class YouTubeLookupTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `handles every YouTube link form`() {
        val links =
            listOf(
                "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=42s",
                "https://youtu.be/dQw4w9WgXcQ?si=abc",
                "https://m.youtube.com/watch?v=dQw4w9WgXcQ",
                "https://music.youtube.com/watch?v=dQw4w9WgXcQ&list=RD",
                "https://www.youtube.com/shorts/dQw4w9WgXcQ",
                "https://www.youtube.com/live/dQw4w9WgXcQ",
                "https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ",
            )
        val lookup = lookup()

        links.forEach { assertTrue(lookup.handles(Url(it)), it) }
    }

    @Test
    fun `does not handle other links`() {
        val links =
            listOf(
                "https://www.youtube.com/@RickAstleyYT",
                "https://www.youtube.com/watch?v=short",
                "https://www.youtube.com/watch",
                "https://youtu.be/",
                "https://vimeo.com/123",
            )
        val lookup = lookup()

        links.forEach { assertFalse(lookup.handles(Url(it)), it) }
    }

    @Test
    fun `splits an artist from the title and cleans it`() {
        val requested = mutableListOf<String>()
        val fixture = Fixtures.read("lookup/youtube-oembed.json")
        val http =
            HttpClient(
                MockEngine { request ->
                    requested += request.url.toString()
                    if (request.url.toString() == OEMBED) {
                        respond(fixture)
                    } else {
                        respond("", HttpStatusCode.NotFound)
                    }
                },
            )

        val result =
            runBlocking { YouTubeLookup(http, diagnostics.log).lookup(Url("https://youtu.be/dQw4w9WgXcQ?si=x")) }

        val guess =
            TrackGuess(
                title = "Never Gonna Give You Up",
                artist = "Rick Astley",
                externalLink = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                isArtistGuessed = true,
                source = "youtube",
            )
        assertEquals<LookupResult>(LookupResult.Found(guess), result, "requested: $requested")
    }

    @Test
    fun `reads the length from the video page`() {
        val routes =
            mapOf(
                OEMBED to Fixtures.read("lookup/youtube-oembed.json"),
                WATCH to Fixtures.read("lookup/youtube-watch.html"),
            )

        val result = runBlocking { lookup(routes).lookup(Url("https://youtu.be/dQw4w9WgXcQ")) }

        assertEquals<LookupResult>(found(lengthMillis = 214_000), result)
    }

    @Test
    fun `keeps the guess without a length when the page fails or states none`() {
        val oEmbed = OEMBED to Fixtures.read("lookup/youtube-oembed.json")

        listOf(mapOf(oEmbed), mapOf(oEmbed, WATCH to "<html></html>")).forEach { routes ->
            assertEquals<LookupResult>(found(lengthMillis = null), resolve(lookup(routes)), "routes: ${routes.keys}")
        }
    }

    @Test
    fun `asks no page when oEmbed fails`() {
        val requested = mutableListOf<String>()
        val http =
            HttpClient(
                MockEngine { request ->
                    requested += request.url.toString()
                    respond("", HttpStatusCode.NotFound)
                },
            )

        assertIs<LookupResult.Failed>(resolve(YouTubeLookup(http, diagnostics.log)))

        assertEquals(listOf(OEMBED), requested)
    }

    @Test
    fun `trusts a Topic channel's name`() {
        val guess = YouTubeOEmbed(title = "Duvet", authorName = "bôa - Topic").toGuess("L")

        assertEquals(TrackGuess(title = "Duvet", artist = "bôa", externalLink = "L", source = "youtube"), guess)
        assertFalse(guess.isArtistGuessed)
    }

    @Test
    fun `falls back to the channel as a guessed artist`() {
        val guess = YouTubeOEmbed(title = "Duvet (Official Video)", authorName = "boaVEVO").toGuess("L")

        val expected =
            TrackGuess(title = "Duvet", artist = "boa", externalLink = "L", isArtistGuessed = true, source = "youtube")
        assertEquals(expected, guess)
        assertEquals(expected.copy(artist = null), YouTubeOEmbed(title = "Duvet").toGuess("L"))
    }

    @Test
    fun `reports an unknown video as failed`() {
        assertIs<LookupResult.Failed>(resolve(lookup()))
    }

    @Test
    fun `reports an unreadable or titleless answer as failed`() {
        listOf("nope", """{"title":""}""").forEach { body ->
            assertIs<LookupResult.Failed>(resolve(lookup(mapOf(OEMBED to body))), body)
        }
    }

    @Test
    fun `does not handle a link without a video id when asked anyway`() {
        val result = runBlocking { lookup().lookup(Url("https://www.youtube.com/@RickAstleyYT")) }

        assertEquals<LookupResult>(LookupResult.NotHandled, result)
    }

    /** A lookup whose client answers from [routes] and which writes to the test's trace. */
    private fun lookup(routes: Map<String, String> = emptyMap()): YouTubeLookup =
        YouTubeLookup(mockHttpClient(routes), diagnostics.log)

    /** What [lookup] makes of the usual video link. */
    private fun resolve(lookup: YouTubeLookup): LookupResult = runBlocking { lookup.lookup(Url(WATCH)) }

    /** The guess expected from the recorded oEmbed answer, with [lengthMillis] from the page. */
    private fun found(lengthMillis: Long?): LookupResult {
        val guess =
            TrackGuess(
                title = "Never Gonna Give You Up",
                artist = "Rick Astley",
                lengthMillis = lengthMillis,
                externalLink = WATCH,
                isArtistGuessed = true,
                source = "youtube",
            )
        return LookupResult.Found(guess)
    }

    private companion object {
        const val WATCH = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        const val OEMBED =
            "https://www.youtube.com/oembed?url=https%3A%2F%2Fwww.youtube.com%2Fwatch%3Fv%3DdQw4w9WgXcQ&format=json"
    }
}
