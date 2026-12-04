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
 * [AppleMusicLookup] against a mock engine. The requests run in `runBlocking`: the engine answers on its own
 * thread, and virtual time would skip past the request timeout while it does.
 */
class AppleMusicLookupTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `handles album links with a track and song links`() {
        val links =
            listOf(
                "https://music.apple.com/us/album/never-gonna-give-you-up/1773292758?i=1773293184",
                SONG_LINK,
                "https://geo.music.apple.com/gb/album/x/1?i=2",
                "https://itunes.apple.com/us/album/x/1?i=2",
            )
        val lookup = lookup()

        links.forEach { assertTrue(lookup.handles(Url(it)), it) }
    }

    @Test
    fun `does not handle albums, artists or other hosts`() {
        val links =
            listOf(
                "https://music.apple.com/us/album/x/1773292758",
                "https://music.apple.com/us/artist/rick-astley/669771",
                "https://music.apple.com/us/album/x/1?i=abc",
                "https://music.apple.com/",
                "https://example.com/?i=1",
                "https://example.com/us/song/x/1",
            )
        val lookup = lookup()

        links.forEach { assertFalse(lookup.handles(Url(it)), it) }
    }

    @Test
    fun `reads the storefront`() {
        assertEquals("gb", storefront(Url("https://music.apple.com/gb/album/x/1?i=2")))
        assertEquals("us", storefront(Url("https://music.apple.com/album/x/1?i=2")))
        assertEquals("2", trackId(Url("https://music.apple.com/album/x/1?i=2")))
    }

    @Test
    fun `maps a recorded track`() {
        val result = resolve(Fixtures.read("lookup/applemusic-lookup.json"))

        val guess =
            TrackGuess(
                title = "Never Gonna Give You Up",
                artist = "Rick Astley",
                album = "The Best Of Me: Never Edition",
                lengthMillis = 213_960,
                externalLink = "https://music.apple.com/us/album/never-gonna-give-you-up/1773292758?i=1773293184",
                source = "applemusic",
            )
        assertEquals<LookupResult>(LookupResult.Found(guess), result)
    }

    @Test
    fun `an answer without a count or results reads as empty`() {
        val answer = ITunesLookup()

        assertEquals(0, answer.resultCount)
        assertEquals(emptyList(), answer.results)
    }

    @Test
    fun `an unknown track fails`() {
        val bodies =
            listOf(
                """{"resultCount":0,"results":[]}""",
                """{"resultCount":1,"results":[{"wrapperType":"collection","trackName":"x"}]}""",
                """{"resultCount":1,"results":[{"wrapperType":"track","trackName":" "}]}""",
                "nope",
            )

        bodies.forEach { assertIs<LookupResult.Failed>(resolve(it), it) }
        assertIs<LookupResult.Failed>(runBlocking { lookup().lookup(Url(SONG_LINK)) })
    }

    @Test
    fun `keeps the pasted link when the answer has none`() {
        val result = resolve("""{"resultCount":1,"results":[{"wrapperType":"track","trackName":"Duvet"}]}""")

        val guess = TrackGuess(title = "Duvet", externalLink = SONG_LINK, source = "applemusic")
        assertEquals<LookupResult>(LookupResult.Found(guess), result)
    }

    @Test
    fun `does not handle a link without a track id when asked anyway`() {
        val result = runBlocking { lookup().lookup(Url("https://music.apple.com/us/artist/rick-astley/669771")) }

        assertEquals<LookupResult>(LookupResult.NotHandled, result)
    }

    /** A lookup whose client answers from [routes] and which writes to the test's trace. */
    private fun lookup(routes: Map<String, String> = emptyMap()): AppleMusicLookup =
        AppleMusicLookup(mockHttpClient(routes), diagnostics.log)

    /** What the song link comes to when the lookup API answers [body]. */
    private fun resolve(body: String): LookupResult =
        runBlocking { lookup(mapOf(ADDRESS to body)).lookup(Url(SONG_LINK)) }

    private companion object {
        const val SONG_LINK = "https://music.apple.com/us/song/never-gonna-give-you-up/1773293184"
        const val ADDRESS = "https://itunes.apple.com/lookup?id=1773293184&country=us&entity=song"
    }
}
