package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import android.media.MediaDescription
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.RawTrack
import zone.thewired.droid.feature.autoscrobble.AutoScrobbleShadows.ShadowQueueMediaController
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** How a media session reads as a [PlaySnapshot]. */
@RunWith(AndroidJUnit4::class)
@Config(shadows = [ShadowQueueMediaController::class])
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
    fun `reads the media ID, video ID and artwork address`() {
        val metadata =
            MediaMetadata
                .Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, "Duvet")
                .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, "6rqhFgbbKwnb9MLmUQDhG6")
                .putString("videoId", "dQw4w9WgXcQ")
                .putString(MediaMetadata.METADATA_KEY_ART_URI, "content://art")
                .build()

        val expected =
            RawTrack(
                title = "Duvet",
                mediaId = "6rqhFgbbKwnb9MLmUQDhG6",
                videoId = "dQw4w9WgXcQ",
                artUri = "content://art",
            )
        assertEquals(expected, metadata.toRawTrack(player = "p"))
    }

    @Test
    fun `falls back through the artwork keys`() {
        val keys =
            listOf(
                MediaMetadata.METADATA_KEY_ART_URI,
                MediaMetadata.METADATA_KEY_ALBUM_ART_URI,
                MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI,
            )

        keys.indices.forEach { first ->
            val builder = MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, "Duvet")
            keys.take(first).forEach { builder.putString(it, " ") }
            keys.drop(first).forEach { builder.putString(it, "content://$it") }

            assertEquals("content://${keys[first]}", builder.build().toRawTrack(player = "p")?.artUri)
        }
    }

    @Test
    fun `never reads the media URI`() {
        val metadata =
            MediaMetadata
                .Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, "Duvet")
                .putString(MediaMetadata.METADATA_KEY_MEDIA_URI, "https://host/stream?p=secret")
                .build()

        assertEquals(RawTrack("Duvet"), metadata.toRawTrack(player = "p"))
    }

    @Test
    fun `reads ViMusic's ID from the active queue item`() {
        val controller = queued(AutoScrobbleFixtures.controller(context, "it.vfsfitvnm.vimusic"))

        assertEquals("dQw4w9WgXcQ", controller.toSnapshot().track?.queueMediaId)
    }

    @Test
    fun `leaves another app's queue alone`() {
        val controller = queued(AutoScrobbleFixtures.controller(context, "p"))

        assertEquals("", controller.toSnapshot().track?.queueMediaId)
    }

    @Test
    fun `asks for the queue ID only when the player needs it`() {
        val track = RawTrack("Duvet")

        val read = track.withQueueId(player = "it.vfsfitvnm.vimusic", queueId = { "id" })
        val skipped = track.withQueueId(player = "p", queueId = { error("the queue was read") })

        assertEquals(track.copy(queueMediaId = "id"), read)
        assertEquals(track, skipped)
    }

    @Test
    fun `has no queue ID without a state, a queue or the active item`() {
        val controller = queued(AutoScrobbleFixtures.controller(context, "p"))
        assertEquals("dQw4w9WgXcQ", controller.activeQueueMediaId())

        shadowOf(controller).setPlaybackState(queueState(activeId = 8L))
        assertEquals("", controller.activeQueueMediaId())

        Shadow.extract<ShadowQueueMediaController>(controller).items = null
        assertEquals("", controller.activeQueueMediaId())

        shadowOf(controller).setPlaybackState(null)
        assertEquals("", controller.activeQueueMediaId())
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

    /** [controller] with a two-item queue whose second item is playing. */
    private fun queued(controller: MediaController): MediaController {
        Shadow.extract<ShadowQueueMediaController>(controller).items =
            listOf(queueItem(mediaId = "other", queueId = 6L), queueItem(mediaId = "dQw4w9WgXcQ", queueId = 7L))
        shadowOf(controller).setPlaybackState(queueState(activeId = 7L))
        return controller
    }

    /** A queue item of [mediaId] numbered [queueId]. */
    private fun queueItem(
        mediaId: String,
        queueId: Long,
    ): MediaSession.QueueItem {
        val description = MediaDescription.Builder().setMediaId(mediaId).build()
        return MediaSession.QueueItem(description, queueId)
    }

    /** A playing state whose active queue item is [activeId]. */
    private fun queueState(activeId: Long): PlaybackState =
        PlaybackState
            .Builder()
            .setState(PlaybackState.STATE_PLAYING, 0L, 1f)
            .setActiveQueueItemId(activeId)
            .build()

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
