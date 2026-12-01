package zone.thewired.droid.core.data.interactions

import zone.thewired.droid.core.model.Reaction

/**
 * Returns this list with the reader's [emoji] reaction added, or taken back when it is already theirs.
 *
 * [url] is the image of a custom emoji, null for a Unicode one. The other reactions keep their order, and a
 * reaction whose count reaches zero is dropped.
 */
internal fun List<Reaction>.toggled(
    emoji: String,
    url: String?,
): List<Reaction> {
    val existing = firstOrNull { it.emoji == emoji }
    return when {
        existing == null -> this + Reaction(emoji = emoji, url = url, count = 1, isMine = true)
        existing.isMine -> mapNotNull { if (it === existing) it.withdrawn() else it }
        else -> map { if (it === existing) it.copy(count = it.count + 1, isMine = true) else it }
    }
}

/** Returns this reaction without the reader's vote, or null when nobody else is left. */
private fun Reaction.withdrawn(): Reaction? = if (count <= 1) null else copy(count = count - 1, isMine = false)

/** Tells whether the reader's [emoji] reaction is present in this list. */
internal fun List<Reaction>.hasMine(emoji: String): Boolean = any { it.emoji == emoji && it.isMine }
