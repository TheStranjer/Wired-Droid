package zone.thewired.droid.core.nowplaying

import kotlin.test.Test
import kotlin.test.assertEquals

/** What [PlayerFixes] repairs, app by app. */
class PlayerFixesTest {
    /** A track with every field filled and nothing to repair for an unknown app. */
    private val full =
        RawTrack(
            title = "Duvet",
            artist = "bôa",
            album = "Twilight",
            albumArtist = "Boa",
            lengthMillis = 215_000L,
            composer = "Rodgers",
        )

    /** Asserts that [player]'s [before] is read as [after]. */
    private fun assertFixed(
        player: String,
        before: RawTrack,
        after: RawTrack,
    ) {
        assertEquals(after, PlayerFixes.apply(track = before, player = player))
    }

    @Test
    fun `blanks URLs in the name fields for any app`() {
        val before =
            full.copy(
                artist = "https://user:pass@host/stream",
                album = " HTTP://host/stream ",
                albumArtist = "http://host",
                composer = "Https://host",
            )

        val after = full.copy(artist = "", album = "", albumArtist = "", composer = "")
        assertFixed(player = "any", before = before, after = after)
    }

    @Test
    fun `leaves an unknown app unchanged`() {
        assertFixed(player = "any", before = full, after = full)
    }

    @Test
    fun `drops Pandora's offline mark`() {
        assertFixed(
            player = "com.pandora.android",
            before = full.copy(artist = "Ofln - bôa"),
            after = full.copy(albumArtist = ""),
        )
    }

    @Test
    fun `reads Podcast Addict's album artist up to the last bullet`() {
        assertFixed(
            player = "com.bambuna.podcastaddict",
            before = full.copy(artist = "Show", albumArtist = "A • B • C"),
            after = full.copy(artist = "A • B", albumArtist = ""),
        )
        assertFixed(
            player = "com.bambuna.podcastaddict",
            before = full.copy(artist = "A • B", albumArtist = ""),
            after = full.copy(artist = "A", albumArtist = ""),
        )
    }

    @Test
    fun `takes the older Sonos app's artist from the composer`() {
        assertFixed(
            player = "com.sonos.acr",
            before = full,
            after = full.copy(artist = "Rodgers", albumArtist = ""),
        )
        assertFixed(player = "com.sonos.acr", before = full.copy(composer = ""), after = full.copy(composer = ""))
    }

    @Test
    fun `splits the newer Sonos app's artist`() {
        assertFixed(
            player = "com.sonos.acr2",
            before = full.copy(artist = "bôa • Twilight • Kitchen", album = ""),
            after = full.copy(albumArtist = ""),
        )
        assertFixed(player = "com.sonos.acr2", before = full, after = full)
    }

    @Test
    fun `takes Digitally Imported's title from the album`() {
        assertFixed(
            player = "com.audioaddict.di",
            before = full.copy(title = "Channel", artist = "bôa - Duvet", album = "Duvet"),
            after = full.copy(album = "", albumArtist = ""),
        )
        assertFixed(player = "com.audioaddict.di", before = full.copy(album = ""), after = full.copy(album = ""))
    }

    @Test
    fun `drops the album Huawei Music adds to the artist`() {
        assertFixed(
            player = "com.android.mediacenter",
            before = full.copy(artist = "bôa - Twilight"),
            after = full.copy(albumArtist = ""),
        )
        assertFixed(
            player = "com.android.mediacenter",
            before = full.copy(album = ""),
            after = full.copy(album = "", albumArtist = ""),
        )
    }

    @Test
    fun `drops Yandex Music's album artist`() {
        assertFixed(player = "ru.yandex.music", before = full, after = full.copy(albumArtist = ""))
    }

    @Test
    fun `takes Apple Music Classical's artist from the album artist`() {
        assertFixed(
            player = "com.apple.android.music.classical",
            before = full,
            after = full.copy(artist = "Boa", albumArtist = ""),
        )
        assertFixed(
            player = "com.apple.android.music.classical",
            before = full.copy(albumArtist = ""),
            after = full.copy(albumArtist = ""),
        )
    }

    @Test
    fun `reads Apple Music's seconds as seconds`() {
        assertFixed(player = "com.apple.android.music", before = full.copy(lengthMillis = 215L), after = full)
        assertFixed(player = "com.apple.android.music", before = full, after = full)
        assertFixed(
            player = "com.apple.android.music",
            before = full.copy(lengthMillis = null),
            after = full.copy(lengthMillis = null),
        )
    }

    @Test
    fun `ignores BBC Sounds' length`() {
        assertFixed(player = "com.bbc.sounds", before = full, after = full.copy(lengthMillis = null))
    }
}
