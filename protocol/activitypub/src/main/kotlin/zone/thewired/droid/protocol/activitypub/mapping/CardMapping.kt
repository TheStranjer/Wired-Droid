package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.LinkCard
import zone.thewired.droid.core.model.LinkCardKind
import zone.thewired.droid.protocol.activitypub.api.entity.CardEntity

/** The schemes a card's link may use. */
private val LINK_SCHEMES = listOf("https://", "http://")

/** This card as a [LinkCard], or null when its link is not a web address. Blank texts become null. */
internal fun CardEntity.toLinkCard(): LinkCard? {
    if (LINK_SCHEMES.none { url.startsWith(prefix = it, ignoreCase = true) }) return null
    return LinkCard(
        url = url,
        title = title.trim(),
        description = description.trim(),
        imageUrl = image?.takeIf { it.startsWith(prefix = "https://", ignoreCase = true) },
        imageDescription = imageDescription?.takeIf { it.isNotBlank() },
        providerName = providerName?.takeIf { it.isNotBlank() },
        kind = type.toLinkCardKind(),
    )
}

/** The kind this wire name names; anything unknown is a plain link. */
internal fun String.toLinkCardKind(): LinkCardKind =
    when (lowercase()) {
        "photo" -> LinkCardKind.Photo
        "video" -> LinkCardKind.Video
        "rich" -> LinkCardKind.Rich
        else -> LinkCardKind.Link
    }
