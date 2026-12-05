package zone.thewired.droid.core.data.listens

import kotlinx.serialization.Serializable
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import kotlin.time.Instant

/** The stored form of a [PendingListen], with its draft flattened into it. */
@Serializable
internal data class PendingListenDto(
    /** Identifies it in the queue. */
    val id: String,
    /** The package name of the app that played it. */
    val player: String = "",
    /** The draft's title. */
    val title: String,
    /** The draft's artist; blank when unknown. */
    val artist: String = "",
    /** The draft's album; blank when unknown. */
    val album: String = "",
    /** The draft's length in milliseconds, or null when unknown. */
    val lengthMillis: Long? = null,
    /** The draft's web address; blank when there is none. */
    val externalLink: String = "",
    /** The name of the draft's visibility. */
    val visibility: String = Visibility.Public.name,
    /** The storage keys of the accounts it has still to be posted to. */
    val accounts: Set<String> = emptySet(),
    /** Whether it may be posted. */
    val isConfirmed: Boolean = false,
    /** When it entered the queue, in epoch milliseconds. */
    val queuedAt: Long = 0,
    /** The draft's source app name; blank when none is sent. */
    val source: String = "",
    /** The storage keys of the accounts that send the app's name with it. */
    val namedFor: Set<String> = emptySet(),
)

/** This listen in its stored form. */
internal fun PendingListen.toDto(): PendingListenDto =
    PendingListenDto(
        id = id,
        player = player,
        title = draft.title,
        artist = draft.artist,
        album = draft.album,
        lengthMillis = draft.lengthMillis,
        externalLink = draft.externalLink,
        visibility = draft.visibility.name,
        accounts = accounts,
        isConfirmed = isConfirmed,
        queuedAt = queuedAt.toEpochMilliseconds(),
        source = draft.source,
        namedFor = namedFor,
    )

/** The listen this stored form describes; a visibility this version does not know reads as public. */
internal fun PendingListenDto.toListen(): PendingListen =
    PendingListen(
        id = id,
        player = player,
        draft =
            ScrobbleDraft(
                title = title,
                artist = artist,
                album = album,
                lengthMillis = lengthMillis,
                externalLink = externalLink,
                source = source,
                visibility = Visibility.entries.firstOrNull { it.name == visibility } ?: Visibility.Public,
            ),
        accounts = accounts,
        isConfirmed = isConfirmed,
        queuedAt = Instant.fromEpochMilliseconds(queuedAt),
        namedFor = namedFor,
    )
