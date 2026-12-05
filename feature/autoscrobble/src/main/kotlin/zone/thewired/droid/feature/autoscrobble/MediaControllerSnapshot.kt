package zone.thewired.droid.feature.autoscrobble

import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.PlayerFixes
import zone.thewired.droid.core.nowplaying.RawTrack

/** The Spotify playback-state extra that is false while Spotify plays on another device. */
private const val SPOTIFY_LOCAL_PLAYBACK = "com.spotify.music.extra.ACTIVE_PLAYBACK_LOCAL"

/** The metadata key Media3 and compat sessions set to 1 for an ad; the framework does not expose it. */
private const val KEY_ADVERTISEMENT = "android.media.metadata.ADVERTISEMENT"

/** Yamaha MusicCast, whose sessions without controls show what other devices play. */
private const val MUSICCAST = "com.yamaha.av.musiccastcontroller"

/** What this session's app plays now. */
internal fun MediaController.toSnapshot(): PlaySnapshot {
    val state = playbackState
    val actions = state?.actions ?: 0L
    val isOtherDevice = packageName == MUSICCAST && actions == 0L
    return PlaySnapshot(
        player = packageName,
        track = if (isOtherDevice) null else metadata?.toRawTrack(player = packageName),
        isPlaying = state?.state == PlaybackState.STATE_PLAYING,
        positionMillis = state?.run { position.takeIf { it >= 0 } },
        isRemote = isRemote(),
    )
}

/** This metadata as [player] meant it, or null when it is an ad or has no title. */
internal fun MediaMetadata.toRawTrack(player: String): RawTrack? {
    if (getLong(KEY_ADVERTISEMENT) != 0L) return null
    val title = getString(MediaMetadata.METADATA_KEY_TITLE) ?: getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
    if (title.isNullOrBlank()) return null
    val raw =
        RawTrack(
            title = title,
            artist = getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
            album = getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty(),
            albumArtist = getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty(),
            lengthMillis = getLong(MediaMetadata.METADATA_KEY_DURATION).takeIf { it > 0 },
            composer = getString(MediaMetadata.METADATA_KEY_COMPOSER).orEmpty(),
        )
    return PlayerFixes.apply(track = raw, player = player).takeIf { it.title.isNotBlank() }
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
