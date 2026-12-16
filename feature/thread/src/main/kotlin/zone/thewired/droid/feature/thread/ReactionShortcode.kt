package zone.thewired.droid.feature.thread

import zone.thewired.droid.core.model.Reaction

/**
 * The shortcode the reactions screen writes beside a custom emoji, with its colons and, for a remote emoji, its
 * `@host`: `:blobcat:` or `:blobcat@other.example:`; null for a Unicode emoji, which needs no name.
 */
internal fun Reaction.shownShortcode(): String? = url?.let { ":$emoji:" }
