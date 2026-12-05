package zone.thewired.droid.feature.autoscrobble

import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.PlayerCatalogue
import zone.thewired.droid.core.nowplaying.PlayerFixes
import zone.thewired.droid.core.nowplaying.PlayerQuirk
import zone.thewired.droid.core.nowplaying.RawTrack

/** The Spotify playback-state extra that is false while Spotify plays on another device. */
private const val SPOTIFY_LOCAL_PLAYBACK = "com.spotify.music.extra.ACTIVE_PLAYBACK_LOCAL"

/** The metadata key Media3 and compat sessions set to 1 for an ad; the framework does not expose it. */
private const val KEY_ADVERTISEMENT = "android.media.metadata.ADVERTISEMENT"

/** Yamaha MusicCast, whose sessions without controls show what other devices play. */
private const val MUSICCAST = "com.yamaha.av.musiccastcontroller"

/** The text key some players put their video ID under. */
private const val KEY_VIDEO_ID = "videoId"

/**
 * The metadata keys that can hold the artwork address, best first. `METADATA_KEY_MEDIA_URI` is never read:
 * for Subsonic clients it is a stream URL that carries the user's credentials.
 */
private val ART_URI_KEYS =
    listOf(
        MediaMetadata.METADATA_KEY_ART_URI,
        MediaMetadata.METADATA_KEY_ALBUM_ART_URI,
        MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI,
    )

/** What this session's app plays now. */
internal fun MediaController.toSnapshot(): PlaySnapshot {
    val state = playbackState
    val actions = state?.actions ?: 0L
    val isOtherDevice = packageName == MUSICCAST && actions == 0L
    val track = if (isOtherDevice) null else metadata?.toRawTrack(player = packageName)
    return PlaySnapshot(
        player = packageName,
        track = track?.withQueueId(player = packageName, queueId = { activeQueueMediaId() }),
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
            mediaId = getString(MediaMetadata.METADATA_KEY_MEDIA_ID).orEmpty(),
            videoId = getString(KEY_VIDEO_ID).orEmpty(),
            artUri = artUri(),
        )
    return PlayerFixes.apply(track = raw, player = player).takeIf { it.title.isNotBlank() }
}

/** The first artwork address this metadata gives, or blank. */
private fun MediaMetadata.artUri(): String =
    ART_URI_KEYS.firstNotNullOfOrNull { key -> getString(key)?.takeIf { it.isNotBlank() } }.orEmpty()

/** This track with [queueId] when [player] has its ID only on the queue; [queueId] is not called otherwise. */
internal fun RawTrack.withQueueId(
    player: String,
    queueId: () -> String,
): RawTrack =
    if (PlayerQuirk.IdInQueue in PlayerCatalogue.profile(player).quirks) copy(queueMediaId = queueId()) else this

/** The media ID of this session's active queue item, or blank. */
internal fun MediaController.activeQueueMediaId(): String {
    val active = playbackState?.activeQueueItemId ?: return ""
    return queue
        ?.firstOrNull { it.queueId == active }
        ?.description
        ?.mediaId
        .orEmpty()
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
