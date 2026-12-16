package zone.thewired.droid.core.emoji

/**
 * The emoji of [this] list that [query] finds, best first: an exact name or shortcode, then a name word or a
 * shortcode that starts with it, then any name, keyword or shortcode that contains it; ties keep the list's order.
 * The query is trimmed, lower-cased and stripped of surrounding colons; a blank query finds nothing.
 */
public fun List<UnicodeEmoji>.search(query: String): List<UnicodeEmoji> {
    val needle = query.trim().trim(':').lowercase()
    if (needle.isEmpty()) return emptyList()
    return asSequence()
        .mapNotNull { emoji -> emoji.rankFor(needle)?.let { rank -> emoji to rank } }
        .sortedBy { it.second }
        .map { it.first }
        .toList()
}

/**
 * How well [needle] matches this emoji: 0 exact, 1 a word or shortcode starts with it, 2 contains it, null not at
 * all.
 */
private fun UnicodeEmoji.rankFor(needle: String): Int? =
    when {
        name == needle || needle in shortcodes -> 0
        name.split(' ').any { it.startsWith(needle) } || shortcodes.any { it.startsWith(needle) } -> 1
        name.contains(needle) || keywords.any { it.contains(needle) } || shortcodes.any { it.contains(needle) } -> 2
        else -> null
    }
