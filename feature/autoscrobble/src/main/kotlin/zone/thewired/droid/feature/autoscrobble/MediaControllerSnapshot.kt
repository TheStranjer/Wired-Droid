package zone.thewired.droid.feature.autoscrobble

import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.RawTrack

/** The Spotify playback-state extra that is false while Spotify plays on another device. */
private const val SPOTIFY_LOCAL_PLAYBACK = "com.spotify.music.extra.ACTIVE_PLAYBACK_LOCAL"

/** What this session's app plays now. */
internal fun MediaController.toSnapshot(): PlaySnapshot {
    val state = playbackState
    return PlaySnapshot(
        player = packageName,
        track = metadata?.toRawTrack(),
        isPlaying = state?.state == PlaybackState.STATE_PLAYING,
        positionMillis = state?.run { position.takeIf { it >= 0 } },
        isRemote = isRemote(),
    )
}

/** This metadata as a [RawTrack], or null when it has no title. */
internal fun MediaMetadata.toRawTrack(): RawTrack? {
    val title = getString(MediaMetadata.METADATA_KEY_TITLE) ?: getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
    if (title.isNullOrBlank()) return null
    return RawTrack(
        title = title,
        artist = getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
        album = getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty(),
        albumArtist = getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty(),
        lengthMillis = getLong(MediaMetadata.METADATA_KEY_DURATION).takeIf { it > 0 },
    )
}

/** Whether this session plays somewhere other than this phone. */
internal fun MediaController.isRemote(): Boolean =
    reachablePlaybackInfo()?.playbackType == MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE ||
        playbackState?.extras?.getBoolean(SPOTIFY_LOCAL_PLAYBACK, true) == false

/**
 * This session's playback info, or null when the session cannot be reached. The SDK declares it non-null, so
 * it is read through this nullable type: on the property itself a safe call does not compile.
 */
private fun MediaController.reachablePlaybackInfo(): MediaController.PlaybackInfo? = playbackInfo
