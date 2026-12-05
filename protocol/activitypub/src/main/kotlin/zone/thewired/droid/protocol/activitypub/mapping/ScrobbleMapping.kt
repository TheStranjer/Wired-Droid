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
        lengthMillis = length,
        externalLink = (externalLink ?: externalLinkCamel)?.ifBlank { null },
        createdAt = parseInstantOrEpoch(createdAt),
        source = source?.ifBlank { null },
    )
