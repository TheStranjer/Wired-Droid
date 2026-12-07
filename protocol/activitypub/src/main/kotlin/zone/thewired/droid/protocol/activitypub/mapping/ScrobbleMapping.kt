package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.protocol.activitypub.api.entity.ScrobbleEntity

/** This entity as a [Scrobble]; handles are written relative to [localHost]. Blank texts become null. */
internal fun ScrobbleEntity.toScrobble(localHost: String): Scrobble =
    Scrobble(
        id = id,
        account = account.toAuthor(localHost),
        title = title,
        artist = artist?.ifBlank { null },
        album = album?.ifBlank { null },
        lengthMillis = lengthMillisOf(length),
        externalLink = (externalLink ?: externalLinkCamel)?.ifBlank { null },
        createdAt = parseInstantOrEpoch(createdAt),
        source = source?.ifBlank { null },
    )

/** Lengths below this are seconds: some scrobblers send seconds, and no listen is under ten seconds long. */
private const val SECONDS_BELOW = 10_000L

/** Milliseconds in a second. */
private const val MILLIS_PER_SECOND = 1_000L

/** The wire [length] in milliseconds: null when absent, zero or less; read as seconds below [SECONDS_BELOW]. */
internal fun lengthMillisOf(length: Long?): Long? =
    when {
        length == null || length <= 0 -> null
        length < SECONDS_BELOW -> length * MILLIS_PER_SECOND
        else -> length
    }
