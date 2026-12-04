package zone.thewired.droid.core.trackinfo

import zone.thewired.droid.core.testing.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What [PageMetadata] and [parseIsoDuration] read from recorded and made-up pages. */
class PageMetadataTest {
    @Test
    fun `reads the meta tags of a recorded page`() {
        val page = PageMetadata.parse(Fixtures.read("page/spotify-head.html"))

        assertEquals("Never Gonna Give You Up", page.meta["og:title"])
        assertEquals("214", page.meta["music:duration"])
        assertEquals("music.song", page.meta["og:type"])
        assertEquals(
            "https://open.spotify.com/oembed?url=https%3A%2F%2Fopen.spotify.com%2Ftrack%2F4cOdK2wGLETKBW3PvgPWqT",
            page.oEmbedLink,
        )
        assertNull(page.recording)
    }

    @Test
    fun `reads a recording from json-ld`() {
        val page = PageMetadata.parse(Fixtures.read("page/bandcamp-head.html"))

        assertEquals(
            PageMetadata.Recording(
                name = "Sweden",
                artist = "C418",
                album = "Minecraft - Volume Alpha",
                lengthMillis = 215_000,
            ),
            page.recording,
        )
    }

    @Test
    fun `finds a recording in a graph or a list and a plain-string artist`() {
        val graph = """{"@graph":[{"@type":"WebPage"},{"@type":["MusicRecording"],"name":"A","byArtist":"B"}]}"""
        val list = """[1,{"@type":"WebPage"},{"@type":"MusicRecording","name":"A","byArtist":"B"}]"""

        assertEquals(recording(artist = "B"), recordingIn(graph))
        assertEquals(recording(artist = "B"), recordingIn(list))
    }

    @Test
    fun `takes an artist and an album from the first object of a list`() {
        val json =
            """{"@type":"MusicRecording","name":"A","byArtist":[{"name":"B"},{"name":"C"}],""" +
                """"inAlbum":[{"name":"D"}],"duration":"soon"}"""

        assertEquals(recording(artist = "B", album = "D"), recordingIn(json))
    }

    @Test
    fun `leaves out names that are not strings`() {
        val json = """{"@type":"MusicRecording","name":"A","byArtist":7,"inAlbum":{"name":null},"duration":214}"""

        assertEquals(recording(), recordingIn(json))
        assertNull(recordingIn("""{"@type":"MusicRecording","name":7}"""))
        assertNull(recordingIn("""{"name":"A"}"""))
        assertNull(recordingIn(""""MusicRecording""""))
    }

    @Test
    fun `skips broken json-ld and recordings without a name`() {
        val html = script("{not json") + script("""{"@type":"MusicRecording","name":"A"}""")

        assertEquals(recording(), PageMetadata.parse(html).recording)
        assertNull(recordingIn("""{"@type":"MusicRecording"}"""))
    }

    @Test
    fun `decodes entities and reads single-quoted and unquoted attributes`() {
        val page =
            PageMetadata.parse(
                "<meta property='og:title' content='Tom &amp; Jerry &#39;n&#x27; me'><meta name=x content=y>",
            )

        assertEquals("Tom & Jerry 'n' me", page.meta["og:title"])
        assertEquals("y", page.meta["x"])
    }

    @Test
    fun `decodes each entity once and keeps unknown ones`() {
        val page =
            PageMetadata.parse(
                """<meta name="a" content="&quot;&apos;&lt;&gt;&#X41;&amp;lt;&nbsp;&#99999999;&#99999999999;">""",
            )

        assertEquals(""""'<>A&lt;&nbsp;&#99999999;&#99999999999;""", page.meta["a"])
    }

    @Test
    fun `the first meta of a key wins, and keys are lowercased`() {
        val page =
            PageMetadata.parse(
                """<META PROPERTY="OG:Title" CONTENT="first"><meta name="og:title" content="second">""" +
                    """<meta content="no key"><meta name="no-content">""",
            )

        assertEquals(mapOf("og:title" to "first"), page.meta)
    }

    @Test
    fun `finds only an alternate link to a json oembed answer`() {
        val page =
            PageMetadata.parse(
                """<link rel="canonical" type="application/json+oembed" href="a">""" +
                    """<link rel="alternate" type="text/xml+oembed" href="b">""" +
                    """<LINK REL="Alternate" TYPE="Application/JSON+oEmbed" HREF="c?d=1&amp;e=2">""",
            )

        assertEquals("c?d=1&e=2", page.oEmbedLink)
    }

    @Test
    fun `reads iso 8601 durations`() {
        listOf(
            "PT3M35S" to 215_000L,
            "P00H03M35S" to 215_000L,
            "PT1H" to 3_600_000L,
            "P1DT1S" to 86_401_000L,
            "PT0.5S" to 500L,
            "P" to null,
            "" to null,
            "3:35" to null,
        ).forEach { (text, expected) ->
            assertEquals(expected, parseIsoDuration(text), "parseIsoDuration of <$text>")
        }
    }

    @Test
    fun `an empty page has nothing`() {
        assertEquals(PageMetadata(emptyMap(), null, null), PageMetadata.parse(""))
    }

    @Test
    fun `reads microdata meta tags of recorded YouTube pages`() {
        listOf("page/youtube-mobile-head.html", "page/youtube-desktop-head.html").forEach { fixture ->
            val page = PageMetadata.parse(Fixtures.read(fixture))

            assertEquals("PT3M34S", page.meta["duration"], fixture)
            assertEquals(
                "Rick Astley - Never Gonna Give You Up (Official Video) (4K Remaster)",
                page.meta["name"],
                fixture,
            )
            assertEquals("video.other", page.meta["og:type"], fixture)
            assertEquals(
                "https://www.youtube.com/oembed?format=json" +
                    "&url=https%3A%2F%2Fwww.youtube.com%2Fwatch%3Fv%3DdQw4w9WgXcQ",
                page.oEmbedLink,
                fixture,
            )
        }
    }

    @Test
    fun `reads microdata meta tags of a recorded SoundCloud page`() {
        val page = PageMetadata.parse(Fixtures.read("page/soundcloud-head.html"))

        assertEquals("PT00H03M33S", page.meta["duration"])
        assertEquals("SoundCloud", page.meta["og:site_name"])
        assertEquals("Forss", page.meta["name"])
        assertNull(page.oEmbedLink)
    }

    @Test
    fun `property and name beat itemprop on the same tag`() {
        val page =
            PageMetadata.parse(
                """<meta property="a" itemprop="b" content="1"><meta name="c" itemprop="d" content="2">""" +
                    """<meta itemprop="E" content="3">""",
            )

        assertEquals(mapOf("a" to "1", "c" to "2", "e" to "3"), page.meta)
    }

    @Test
    fun `the first meta of a key wins across property, name and itemprop`() {
        val page =
            PageMetadata.parse("""<meta itemprop="duration" content="PT1S"><meta name="duration" content="PT2S">""")

        assertEquals("PT1S", page.meta["duration"])
    }

    @Test
    fun `states the length of recorded pages`() {
        listOf(
            "page/youtube-mobile-head.html" to 214_000L,
            "page/youtube-desktop-head.html" to 214_000L,
            "page/soundcloud-head.html" to 213_000L,
            "page/bandcamp-head.html" to 215_000L,
            "page/spotify-head.html" to 214_000L,
        ).forEach { (fixture, expected) ->
            assertEquals(expected, PageMetadata.parse(Fixtures.read(fixture)).statedLengthMillis(), fixture)
        }
    }

    @Test
    fun `prefers the stated lengths in order`() {
        val all =
            mapOf("music:duration" to "2", "video:duration" to "3", "og:video:duration" to "4", "duration" to "PT5S")

        assertEquals(1_000L, statedLength(all, timed(1_000)))
        assertEquals(2_000L, statedLength(all))
        assertEquals(3_000L, statedLength(all - "music:duration"))
        assertEquals(4_000L, statedLength(all - "music:duration" - "video:duration"))
        assertEquals(5_000L, statedLength(mapOf("duration" to " PT5S ")))
        assertEquals(2_500L, statedLength(mapOf("music:duration" to "2.5")))
    }

    @Test
    fun `skips unreadable and empty lengths`() {
        val next = mapOf("music:duration" to "2")

        assertEquals(2_000L, statedLength(next, timed(0)))
        assertEquals(2_000L, statedLength(next, timed(null)))
        assertNull(statedLength(emptyMap(), timed(0)))
        listOf("0", "-3", "soon").forEach { text ->
            assertNull(statedLength(mapOf("music:duration" to text)), "music:duration of <$text>")
        }
        listOf("PT0S", "3:34").forEach { text ->
            assertNull(statedLength(mapOf("duration" to text)), "duration of <$text>")
        }
        assertEquals(60_000L, statedLength(mapOf("music:duration" to "x", "duration" to "PT1M")))
        assertNull(PageMetadata(emptyMap(), null, null).statedLengthMillis())
    }

    /** The length stated by a page of these [meta] tags and this [recording]. */
    private fun statedLength(
        meta: Map<String, String>,
        recording: PageMetadata.Recording? = null,
    ): Long? = PageMetadata(meta = meta, recording = recording, oEmbedLink = null).statedLengthMillis()

    /** The recording called `A` that lasts [lengthMillis]. */
    private fun timed(lengthMillis: Long?): PageMetadata.Recording = recording().copy(lengthMillis = lengthMillis)

    /** The recording called `A`, of no known length, by [artist] on [album]. */
    private fun recording(
        artist: String? = null,
        album: String? = null,
    ): PageMetadata.Recording = PageMetadata.Recording(name = "A", artist = artist, album = album, lengthMillis = null)

    /** A JSON-LD block holding [json]. */
    private fun script(json: String): String = """<script type="application/ld+json">$json</script>"""

    /** The recording of a page whose only JSON-LD block holds [json]. */
    private fun recordingIn(json: String): PageMetadata.Recording? = PageMetadata.parse(script(json)).recording
}
