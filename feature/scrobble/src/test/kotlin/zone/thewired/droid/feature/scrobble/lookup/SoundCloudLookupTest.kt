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
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [SoundCloudLookup] against a mock engine. The requests run in `runBlocking`: the engine answers on its own
 * thread, and virtual time would skip past the request timeout while it does.
 */
class SoundCloudLookupTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `handles track links`() {
        val links =
            listOf(
                "https://soundcloud.com/forss/flickermood",
                "https://m.soundcloud.com/forss/flickermood?si=x",
                "https://www.soundcloud.com/forss/flickermood/",
            )
        val lookup = lookup()

        links.forEach { link ->
            assertTrue(lookup.handles(Url(link)), link)
            assertEquals("/forss/flickermood", soundCloudTrackPath(Url(link)), link)
        }
    }

    @Test
    fun `does not handle profiles, sets, short links or other hosts`() {
        val links =
            listOf(
                "https://soundcloud.com",
                "https://soundcloud.com/forss",
                "https://soundcloud.com/forss/sets/soulhack",
                "https://soundcloud.com/forss/likes",
                "https://on.soundcloud.com/abc",
                "https://example.com/a/b",
            )
        val lookup = lookup()

        links.forEach { assertFalse(lookup.handles(Url(it)), it) }
    }

    @Test
    fun `maps a recorded track`() {
        val lookup = lookup(mapOf(OEMBED to Fixtures.read("lookup/soundcloud-oembed.json")))

        val result = resolve(lookup = lookup, link = "$TRACK?si=x")

        val guess =
            TrackGuess(
                title = "Flickermood",
                artist = "Forss",
                externalLink = TRACK,
                isArtistGuessed = true,
                source = "soundcloud",
            )
        assertEquals<LookupResult>(LookupResult.Found(guess), result)
    }

    @Test
    fun `reads the length from the track page`() {
        val routes =
            mapOf(
                OEMBED to Fixtures.read("lookup/soundcloud-oembed.json"),
                TRACK to Fixtures.read("lookup/soundcloud-track.html"),
            )

        val result = resolve(lookup = lookup(routes), link = TRACK)

        val found = assertIs<LookupResult.Found>(result)
        assertEquals(213_000L, found.guess.lengthMillis)
    }

    @Test
    fun `keeps the guess without a length when the page fails`() {
        val lookup = lookup(mapOf(OEMBED to Fixtures.read("lookup/soundcloud-oembed.json")))

        val result = resolve(lookup = lookup, link = TRACK)

        val found = assertIs<LookupResult.Found>(result)
        assertNull(found.guess.lengthMillis)
    }

    @Test
    fun `keeps a title that does not end with its uploader`() {
        val guess = SoundCloudOEmbed(title = "Song (Official Audio)", authorName = "Label").toGuess("L")

        assertEquals("Song", guess.title)
        assertEquals("Label", guess.artist)
        assertNull(SoundCloudOEmbed(title = "Song").toGuess("L").artist)
    }

    @Test
    fun `fails without an answer or a title`() {
        assertIs<LookupResult.Failed>(resolve(lookup = lookup(), link = TRACK))
        listOf("nope", """{"title":""}""").forEach { body ->
            assertIs<LookupResult.Failed>(resolve(lookup = lookup(mapOf(OEMBED to body)), link = TRACK), body)
        }
    }

    @Test
    fun `does not handle a link without a track path when asked anyway`() {
        val result = resolve(lookup = lookup(), link = "https://soundcloud.com/forss")

        assertEquals<LookupResult>(LookupResult.NotHandled, result)
    }

    /** A lookup whose client answers from [routes] and which writes to the test's trace. */
    private fun lookup(routes: Map<String, String> = emptyMap()): SoundCloudLookup =
        SoundCloudLookup(mockHttpClient(routes), diagnostics.log)

    /** What [lookup] makes of [link]. */
    private fun resolve(
        lookup: SoundCloudLookup,
        link: String,
    ): LookupResult = runBlocking { lookup.lookup(Url(link)) }

    private companion object {
        const val TRACK = "https://soundcloud.com/forss/flickermood"
        const val OEMBED =
            "https://soundcloud.com/oembed?format=json&url=https%3A%2F%2Fsoundcloud.com%2Fforss%2Fflickermood"
    }
}
