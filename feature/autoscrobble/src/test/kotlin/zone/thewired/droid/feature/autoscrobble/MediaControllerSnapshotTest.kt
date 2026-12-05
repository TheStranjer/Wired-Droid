package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.RawTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** How a media session reads as a [PlaySnapshot]. */
@RunWith(AndroidJUnit4::class)
class MediaControllerSnapshotTest {
    /** The context sessions are made with. */
    private val context: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun `reads title, artist, album and length`() {
        val metadata =
            MediaMetadata
                .Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, "Duvet")
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "bôa")
                .putString(MediaMetadata.METADATA_KEY_ALBUM, "Twilight")
                .putString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST, "Boa")
                .putLong(MediaMetadata.METADATA_KEY_DURATION, 205_000L)
                .build()

        val expected =
            RawTrack(title = "Duvet", artist = "bôa", album = "Twilight", albumArtist = "Boa", lengthMillis = 205_000L)
        assertEquals(expected, metadata.toRawTrack(player = "p"))
    }

    @Test
    fun `falls back to the display title`() {
        val metadata =
            MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, "Shown").build()

        assertEquals(RawTrack("Shown"), metadata.toRawTrack(player = "p"))
    }

    @Test
    fun `has no track without a title`() {
        assertNull(MediaMetadata.Builder().build().toRawTrack(player = "p"))
        assertNull(AutoScrobbleFixtures.metadata("  ").toRawTrack(player = "p"))
    }

    @Test
    fun `ignores a zero length`() {
        val metadata =
            MediaMetadata
                .Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, "Duvet")
                .putLong(MediaMetadata.METADATA_KEY_DURATION, 0L)
                .build()

        assertEquals(RawTrack("Duvet"), metadata.toRawTrack(player = "p"))
    }

    @Test
    fun `has no track during an ad`() {
        val metadata =
            MediaMetadata
                .Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, "Buy now")
                .putLong("android.media.metadata.ADVERTISEMENT", 1L)
                .build()

        assertNull(metadata.toRawTrack(player = "p"))
    }

    @Test
    fun `reads the composer`() {
        val metadata =
            MediaMetadata
                .Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, "Gymnopédie")
                .putString(MediaMetadata.METADATA_KEY_COMPOSER, "Satie")
                .build()

        assertEquals(RawTrack(title = "Gymnopédie", composer = "Satie"), metadata.toRawTrack(player = "p"))
    }

    @Test
    fun `applies the player's fixes`() {
        val metadata =
            MediaMetadata
                .Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, "Duvet")
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "Ofln - bôa")
                .build()

        val expected = RawTrack(title = "Duvet", artist = "bôa")
        assertEquals(expected, metadata.toRawTrack(player = "com.pandora.android"))
    }

    @Test
    fun `ignores a MusicCast session without controls`() {
        val controller = AutoScrobbleFixtures.controller(context, "com.yamaha.av.musiccastcontroller")
        assertNull(controller.toSnapshot().track)

        val controllable =
            PlaybackState
                .Builder()
                .setState(PlaybackState.STATE_PLAYING, 1_000L, 1f)
                .setActions(PlaybackState.ACTION_PAUSE)
                .build()
        shadowOf(controller).setPlaybackState(controllable)
        assertEquals(RawTrack("Duvet"), controller.toSnapshot().track)

        shadowOf(controller).setPlaybackState(null)
        assertNull(controller.toSnapshot().track)
    }

    @Test
    fun `reads playing and position`() {
        val playing = AutoScrobbleFixtures.controller(context, "p")
        val paused = AutoScrobbleFixtures.controller(context, "p", state = PlaybackState.STATE_PAUSED)

        val expected =
            PlaySnapshot(player = "p", track = RawTrack("Duvet"), isPlaying = true, positionMillis = 1_000L)
        assertEquals(expected, playing.toSnapshot())
        assertEquals(expected.copy(isPlaying = false), paused.toSnapshot())
    }

    @Test
    fun `reads a session that says nothing`() {
        val controller = MediaController(context, MediaSession(context, "t").sessionToken)
        shadowOf(controller).setPackageName("p")

        assertEquals(PlaySnapshot("p", track = null, isPlaying = false), controller.toSnapshot())
    }

    @Test
    fun `marks cast playback remote`() {
        val controller = AutoScrobbleFixtures.controller(context, "p", isRemote = true)

        assertTrue(controller.isRemote())
        assertTrue(controller.toSnapshot().isRemote)
    }

    @Test
    fun `marks Spotify Connect remote`() {
        val controller = AutoScrobbleFixtures.controller(context, "com.spotify.music")
        assertFalse(controller.isRemote())

        shadowOf(controller).setPlaybackState(spotifyState(isLocal = false))
        assertTrue(controller.isRemote())

        shadowOf(controller).setPlaybackState(spotifyState(isLocal = true))
        assertFalse(controller.isRemote())
    }

    /** A playing state carrying Spotify's extra that says whether it plays on this phone. */
    private fun spotifyState(isLocal: Boolean): PlaybackState {
        val extras = Bundle()
        extras.putBoolean("com.spotify.music.extra.ACTIVE_PLAYBACK_LOCAL", isLocal)
        return PlaybackState
            .Builder()
            .setState(PlaybackState.STATE_PLAYING, 1_000L, 1f)
            .setExtras(extras)
            .build()
    }
}
