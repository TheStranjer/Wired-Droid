package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.protocol.activitypub.api.entity.EmojiEntity

/** Maps this wire emoji to the core custom emoji; a blank category becomes none. */
internal fun EmojiEntity.toCustomEmoji(): CustomEmoji =
    CustomEmoji(
        shortcode = shortcode,
        url = url,
        category = category?.takeIf { it.isNotBlank() },
        isVisibleInPicker = isVisibleInPicker,
        domain = domain?.takeIf { it.isNotBlank() },
    )
