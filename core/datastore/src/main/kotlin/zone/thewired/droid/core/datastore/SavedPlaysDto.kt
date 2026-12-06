package zone.thewired.droid.core.datastore

import kotlinx.serialization.Serializable
import zone.thewired.droid.core.nowplaying.PlayProgress
import zone.thewired.droid.core.nowplaying.RawTrack
import kotlin.time.Instant

/** The stored form of a [SavedPlays], which cannot be serialized as it is. */
@Serializable
internal data class SavedPlaysDto(
    /** Epoch milliseconds. */
    val savedAt: Long,
    /** Each player's play, by package name. */
    val plays: Map<String, PlayProgressDto>,
)

/** The stored form of a [PlayProgress], field by field. */
@Serializable
internal data class PlayProgressDto(
    /** What plays. */
    val track: RawTrackDto,
    /** How long it has played, in milliseconds. */
    val playedMillis: Long,
    /** Whether it already counted as a listen. */
    val isCounted: Boolean,
)

/** The stored form of a [RawTrack], field by field. */
@Serializable
internal data class RawTrackDto(
    /** The title field. */
    val title: String,
    /** The artist field. */
    val artist: String = "",
    /** The album field. */
    val album: String = "",
    /** The album artist field. */
    val albumArtist: String = "",
    /** The track's length in milliseconds, or null. */
    val lengthMillis: Long? = null,
    /** The composer field. */
    val composer: String = "",
    /** The session's media ID. */
    val mediaId: String = "",
    /** The player's own `videoId` text key. */
    val videoId: String = "",
    /** The media ID of the active queue item. */
    val queueMediaId: String = "",
    /** The artwork address. */
    val artUri: String = "",
)

/** These plays in their stored form. */
internal fun SavedPlays.toDto(): SavedPlaysDto =
    SavedPlaysDto(
        savedAt = savedAt.toEpochMilliseconds(),
        plays = plays.mapValues { it.value.toDto() },
    )

/** The plays this stored form describes. */
internal fun SavedPlaysDto.toModel(): SavedPlays =
    SavedPlays(
        savedAt = Instant.fromEpochMilliseconds(savedAt),
        plays = plays.mapValues { it.value.toModel() },
    )

/** This play in its stored form. */
private fun PlayProgress.toDto(): PlayProgressDto =
    PlayProgressDto(
        track = track.toDto(),
        playedMillis = playedMillis,
        isCounted = isCounted,
    )

/** The play this stored form describes. */
private fun PlayProgressDto.toModel(): PlayProgress =
    PlayProgress(
        track = track.toModel(),
        playedMillis = playedMillis,
        isCounted = isCounted,
    )

/** This track in its stored form. */
private fun RawTrack.toDto(): RawTrackDto =
    RawTrackDto(
        title = title,
        artist = artist,
        album = album,
        albumArtist = albumArtist,
        lengthMillis = lengthMillis,
        composer = composer,
        mediaId = mediaId,
        videoId = videoId,
        queueMediaId = queueMediaId,
        artUri = artUri,
    )

/** The track this stored form describes. */
private fun RawTrackDto.toModel(): RawTrack =
    RawTrack(
        title = title,
        artist = artist,
        album = album,
        albumArtist = albumArtist,
        lengthMillis = lengthMillis,
        composer = composer,
        mediaId = mediaId,
        videoId = videoId,
        queueMediaId = queueMediaId,
        artUri = artUri,
    )
