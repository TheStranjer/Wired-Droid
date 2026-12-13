package zone.thewired.droid.feature.admin.config

import zone.thewired.droid.core.protocol.admin.ConfigValue

/** These two members as a pair of texts, or null when they are not exactly two Texts. */
internal fun List<ConfigValue>.twoTextsOrNull(): Pair<String, String>? {
    if (size != 2) return null
    val texts = filterIsInstance<ConfigValue.Text>()
    if (texts.size != 2) return null
    return texts.first().text to texts.last().text
}

/** These entries of a pair list as pairs, or null when one of them is neither a Text nor a pair. */
internal fun List<ConfigValue>.allPairsOrNull(): List<Pair<String, String>>? {
    // Empty reads as a blank pair on its own, but is not an entry of a list.
    if (ConfigValue.Empty in this) return null
    val pairs = mapNotNull { it.pairOrNull() }
    return pairs.takeIf { it.size == size }
}

/** These map values as name and text, or null when one of them is not a Text. */
internal fun Map<String, ConfigValue>.textEntriesOrNull(): List<Pair<String, String>>? {
    val texts = entries.mapNotNull { (name, value) -> (value as? ConfigValue.Text)?.let { name to it.text } }
    return texts.takeIf { it.size == size }
}
