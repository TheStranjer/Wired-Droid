package zone.thewired.droid.core.nowplaying

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What [PlayerCatalogue] knows about players. */
class PlayerCatalogueTest {
    @Test
    fun `knows Spotify`() {
        val expected =
            PlayerProfile(
                packageName = "com.spotify.music",
                kind = PlayerKind.Music,
                defaultMode = PlayerMode.Always,
                quirks = setOf(PlayerQuirk.SmartShuffleSuffix),
            )

        assertEquals(expected, PlayerCatalogue.profile("com.spotify.music"))
    }

    @Test
    fun `knows YouTube Music as an uploader-artist app`() {
        val name = "com.google.android.apps.youtube.music"
        val expected =
            PlayerProfile(
                packageName = name,
                kind = PlayerKind.Music,
                defaultMode = PlayerMode.Ask,
                quirks = setOf(PlayerQuirk.ArtistIsUploader),
            )

        assertEquals(expected, PlayerCatalogue.profile(name))
    }

    @Test
    fun `knows YouTube and NewPipe as video apps`() {
        listOf("com.google.android.youtube", "org.schabi.newpipe").forEach { name ->
            assertEquals(PlayerProfile(name, PlayerKind.Video, PlayerMode.Ask), PlayerCatalogue.profile(name))
        }
    }

    @Test
    fun `knows the added music apps`() {
        val expected =
            profiles(
                kind = PlayerKind.Music,
                mode = PlayerMode.Always,
                names =
                    listOf(
                        "org.akanework.gramophone",
                        "com.kabouzeid.gramophone",
                        "com.poupa.vinylmusicplayer",
                        "com.msob7y.namida",
                        "dev.brahmkshatriya.echo",
                        "dev.brahmkshatriya.echo.nightly",
                        "com.android.mediacenter",
                        "com.sonos.acr",
                        "com.sonos.acr2",
                        "deezer.android.tv",
                    ),
            ) +
                profiles(
                    kind = PlayerKind.Music,
                    mode = PlayerMode.Ask,
                    names = listOf("com.yamaha.av.musiccastcontroller"),
                )

        assertEquals(expected, expected.map { PlayerCatalogue.profile(it.packageName) })
    }

    @Test
    fun `knows the added YouTube Music clients as uploader-artist apps`() {
        val expected =
            profiles(
                kind = PlayerKind.Music,
                mode = PlayerMode.Ask,
                names =
                    listOf(
                        "com.malopieds.innertune",
                        "com.anandnet.harmonymusic",
                        "com.maxrave.simpmusic",
                    ),
                quirks = setOf(PlayerQuirk.ArtistIsUploader),
            )

        assertEquals(expected, expected.map { PlayerCatalogue.profile(it.packageName) })
    }

    @Test
    fun `knows ViMusic keeps its ID on the queue`() {
        val name = "it.vfsfitvnm.vimusic"
        val expected =
            PlayerProfile(
                packageName = name,
                kind = PlayerKind.Music,
                defaultMode = PlayerMode.Ask,
                quirks = setOf(PlayerQuirk.ArtistIsUploader, PlayerQuirk.IdInQueue),
            )

        assertEquals(expected, PlayerCatalogue.profile(name))
    }

    @Test
    fun `knows the added video and radio apps`() {
        val expected =
            profiles(
                kind = PlayerKind.Video,
                mode = PlayerMode.Ask,
                names =
                    listOf(
                        "app.smarttube",
                        "org.smarttube.beta",
                        "org.smarttube.stable",
                        "app.smarttube.fdroid",
                        "com.google.android.youtube.tvkids",
                    ),
            ) + profiles(kind = PlayerKind.Radio, mode = PlayerMode.Ask, names = listOf("com.bbc.sounds"))

        assertEquals(expected, expected.map { PlayerCatalogue.profile(it.packageName) })
    }

    @Test
    fun `ignores voice notes`() {
        assertTrue(PlayerCatalogue.profile("org.telegram.messenger").isIgnored)
        assertFalse(PlayerCatalogue.profile("com.spotify.music").isIgnored)
    }

    @Test
    fun `treats an unknown app as off`() {
        val expected = PlayerProfile("com.example.player", PlayerKind.Unknown, PlayerMode.Never)

        assertEquals(expected, PlayerCatalogue.profile("com.example.player"))
    }

    @Test
    fun `lists every package once`() {
        val names = PlayerCatalogue.known.map { it.packageName }

        assertEquals(names.distinct(), names)
    }

    private fun profiles(
        kind: PlayerKind,
        mode: PlayerMode,
        names: List<String>,
        quirks: Set<PlayerQuirk> = emptySet(),
    ): List<PlayerProfile> =
        names.map { PlayerProfile(packageName = it, kind = kind, defaultMode = mode, quirks = quirks) }
}
