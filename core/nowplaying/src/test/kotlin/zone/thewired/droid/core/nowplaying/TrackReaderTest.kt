package zone.thewired.droid.core.nowplaying

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** How [TrackReader] reads each sort of player's fields. */
class TrackReaderTest {
    @Test
    fun `drops voice notes`() {
        assertNull(read("org.telegram.messenger", RawTrack("bôa - Duvet", "bôa")))
    }

    @Test
    fun `drops a blank title`() {
        assertNull(read(SPOTIFY, RawTrack("  ", "bôa")))
    }

    @Test
    fun `reads a music app as it is`() {
        val track = RawTrack(title = " Duvet ", artist = "bôa", album = "Twilight", lengthMillis = 205_000)
        val expected = played(title = "Duvet", artist = "bôa", album = "Twilight", lengthMillis = 205_000)

        assertEquals(expected, read(SPOTIFY, track))
    }

    @Test
    fun `strips Smart Shuffle`() {
        val track = RawTrack("Duvet", "bôa • Smart Shuffle")

        assertEquals("bôa", read(SPOTIFY, track)?.artist)
        assertEquals("bôa • Smart Shuffle", read("deezer.android.app", track)?.artist)
    }

    @Test
    fun `drops an artist that is only a shuffle marker`() {
        val expected = played(title = "Duvet", isArtistGuessed = true)

        assertEquals(expected, read(SPOTIFY, RawTrack("Duvet", "• Smart Shuffle")))
    }

    @Test
    fun `falls back to the album artist`() {
        assertEquals("bôa", read(SPOTIFY, RawTrack("Duvet", " ", albumArtist = " bôa "))?.artist)
    }

    @Test
    fun `marks a music app without an artist as guessed`() {
        val expected = played(title = "Duvet", isArtistGuessed = true)

        assertEquals(expected, read(SPOTIFY, RawTrack("Duvet", album = " ")))
        assertEquals(expected, read("com.example.player", RawTrack("Duvet")))
    }

    @Test
    fun `splits a video title`() {
        val track = RawTrack("bôa - Duvet (Official Video)", "bôaVEVO", "My playlist")
        val expected = played(title = "Duvet", artist = "bôa", isArtistGuessed = true)

        assertEquals(expected, read(YOUTUBE, track))
    }

    @Test
    fun `falls back to the channel`() {
        val track = RawTrack("Duvet (Official Video)", "bôa - Topic")
        val expected = played(title = "Duvet", artist = "bôa", isArtistGuessed = true)

        assertEquals(expected, read(YOUTUBE, track))
    }

    @Test
    fun `leaves a video without a channel with no artist`() {
        val expected = played(title = "Duvet", isArtistGuessed = true)

        assertEquals(expected, read(YOUTUBE, RawTrack("Duvet")))
        assertEquals(expected, read(YOUTUBE, RawTrack("Duvet", "VEVO")))
    }

    @Test
    fun `keeps a title that is only upload tags`() {
        assertEquals("(Official Video)", read(YOUTUBE, RawTrack("(Official Video)"))?.title)
    }

    @Test
    fun `treats YouTube Music's artist as a guess`() {
        val expected = played(title = "Duvet", artist = "bôa", album = "Twilight", isArtistGuessed = true)

        assertEquals(expected, read("com.google.android.apps.youtube.music", RawTrack("Duvet", "bôa", "Twilight")))
    }

    @Test
    fun `reads a podcast episode`() {
        val expected = played(title = "Episode 12", artist = "Some Show", album = "Some Show")

        assertEquals(expected, read(ANTENNAPOD, RawTrack("Episode 12", "Some Show")))
        assertEquals(expected, read(ANTENNAPOD, RawTrack("Episode 12", album = "Some Show")))
    }

    @Test
    fun `reads radio`() {
        val split = played(title = "Duvet", artist = "bôa", isArtistGuessed = true)
        val given = played(title = "Duvet - Live", artist = "bôa")
        val station = played(title = "Radio Paradise", isArtistGuessed = true)

        assertEquals(split, read(TRANSISTOR, RawTrack("bôa - Duvet", lengthMillis = 0)))
        assertEquals(given, read(TRANSISTOR, RawTrack("Duvet - Live", "bôa", lengthMillis = 205_000)))
        assertEquals(station, read(TRANSISTOR, RawTrack("Radio Paradise")))
    }

    @Test
    fun `drops a meaningless length`() {
        assertNull(read(SPOTIFY, RawTrack("Duvet", "bôa", lengthMillis = -1))?.lengthMillis)
        assertNull(read(SPOTIFY, RawTrack("Duvet", "bôa", lengthMillis = 0))?.lengthMillis)
    }

    /** [track] as read for the player the catalogue knows as [packageName]. */
    private fun read(
        packageName: String,
        track: RawTrack,
    ): PlayedTrack? = TrackReader.read(track = track, profile = PlayerCatalogue.profile(packageName))

    /** The listen a test expects; what it leaves out is unknown, and the artist is not a guess. */
    private fun played(
        title: String,
        artist: String? = null,
        album: String? = null,
        lengthMillis: Long? = null,
        isArtistGuessed: Boolean = false,
    ): PlayedTrack =
        PlayedTrack(
            title = title,
            artist = artist,
            album = album,
            lengthMillis = lengthMillis,
            isArtistGuessed = isArtistGuessed,
        )

    private companion object {
        /** A music app with the shuffle quirk. */
        const val SPOTIFY = "com.spotify.music"

        /** A video app. */
        const val YOUTUBE = "com.google.android.youtube"

        /** A podcast app. */
        const val ANTENNAPOD = "de.danoeh.antennapod"

        /** A radio app. */
        const val TRANSISTOR = "org.y20k.transistor"
    }
}
