package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.richtext.PlainExcerpt

/** A short plain-text preview of this post, as [PlainExcerpt] writes it. */
internal fun Post.excerpt(): String =
    PlainExcerpt.from(
        html = content,
        contentWarning = spoilerText,
        emojis = emojis.associate { it.shortcode to it.url },
    )
