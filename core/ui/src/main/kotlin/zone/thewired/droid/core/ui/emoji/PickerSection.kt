package zone.thewired.droid.core.ui.emoji

import zone.thewired.droid.core.model.CustomEmoji

/** One headed group of the picker; a null [title] means "use the custom or the standard heading". */
internal data class PickerSection(
    /** The group's heading, or null for the default one. */
    val title: String?,
    /** The emoji in the group, in the order they are drawn. */
    val choices: List<EmojiChoice>,
)

/**
 * The groups the picker draws for [emojis] and the search text [query].
 *
 * Custom emoji (when [isCustomAllowed]) that the server wants offered and whose shortcode contains the
 * trimmed [query] come first, grouped by category in first-seen order. The standard emoji follow, but
 * only while the query is blank.
 */
internal fun pickerSections(
    emojis: List<CustomEmoji>,
    query: String,
    isCustomAllowed: Boolean,
): List<PickerSection> {
    val needle = query.trim()
    val custom = if (isCustomAllowed) customSections(emojis = emojis, needle = needle) else emptyList()
    val standard =
        if (needle.isEmpty()) {
            listOf(PickerSection(title = null, choices = STANDARD_EMOJI.map { EmojiChoice(emoji = it, url = null) }))
        } else {
            emptyList()
        }
    return custom + standard
}

/** The custom [emojis] shown in the picker whose shortcode contains [needle], one section per category. */
private fun customSections(
    emojis: List<CustomEmoji>,
    needle: String,
): List<PickerSection> =
    emojis
        .asSequence()
        .filter { it.isVisibleInPicker && it.shortcode.contains(needle, ignoreCase = true) }
        .groupBy { it.category?.takeIf { category -> category.isNotBlank() } }
        .map { (category, group) ->
            PickerSection(title = category, choices = group.map { EmojiChoice(emoji = it.shortcode, url = it.url) })
        }
