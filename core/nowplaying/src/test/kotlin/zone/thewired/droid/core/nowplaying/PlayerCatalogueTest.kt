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
}
