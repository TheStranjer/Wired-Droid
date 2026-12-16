package zone.thewired.droid.core.ui.emoji

import zone.thewired.droid.core.emoji.EmojiGroup
import zone.thewired.droid.core.emoji.UnicodeEmoji
import zone.thewired.droid.core.emoji.search
import zone.thewired.droid.core.model.CustomEmoji

/** What a section of the picker is headed with. */
internal sealed interface PickerHeading {
    /** A group of the server's custom emoji: its category, or null for those without one. */
    data class Custom(
        /** The category's name. */
        val category: String?,
    ) : PickerHeading

    /** A standard Unicode group. */
    data class Standard(
        /** The group. */
        val group: EmojiGroup,
    ) : PickerHeading

    /** The Unicode emoji a search found, best first. */
    data object Matches : PickerHeading
}

/** One headed group of the picker. */
internal data class PickerSection(
    /** What the group is headed with. */
    val heading: PickerHeading,
    /** The emoji in the group, in the order they are drawn. */
    val choices: List<EmojiChoice>,
)

/**
 * The groups the picker draws. Custom [emojis] come first (when [isCustomAllowed]): those the server offers, whose
 * shortcode or category contains the trimmed [query], one section per category in first-seen order. Then, with a
 * blank query, every one of [unicode] under its standard group; with a query, one section of the Unicode emoji it
 * finds, best first.
 */
internal fun pickerSections(
    emojis: List<CustomEmoji>,
    unicode: List<UnicodeEmoji>,
    query: String,
    isCustomAllowed: Boolean,
): List<PickerSection> {
    val needle = query.trim()
    val custom = if (isCustomAllowed) customSections(emojis = emojis, needle = needle) else emptyList()
    return custom + unicodeSections(unicode = unicode, needle = needle)
}

/** The custom [emojis] shown in the picker whose shortcode or category contains [needle], by category. */
private fun customSections(
    emojis: List<CustomEmoji>,
    needle: String,
): List<PickerSection> =
    emojis
        .asSequence()
        .filter { it.isOfferedFor(needle) }
        .groupBy { it.category?.takeIf { category -> category.isNotBlank() } }
        .map { (category, group) ->
            PickerSection(
                heading = PickerHeading.Custom(category),
                choices = group.map { EmojiChoice(emoji = it.shortcode, url = it.url) },
            )
        }

/** Whether the server offers this emoji in the picker and its shortcode or category contains [needle]. */
private fun CustomEmoji.isOfferedFor(needle: String): Boolean =
    isVisibleInPicker &&
        (shortcode.contains(needle, ignoreCase = true) || category.orEmpty().contains(needle, ignoreCase = true))

/** The standard groups of [unicode] when [needle] is blank, else what [needle] finds in it, if anything. */
private fun unicodeSections(
    unicode: List<UnicodeEmoji>,
    needle: String,
): List<PickerSection> {
    if (needle.isEmpty()) {
        return unicode
            .groupBy { it.group }
            .map { (group, members) -> PickerSection(PickerHeading.Standard(group), members.map { it.toChoice() }) }
    }
    val found = unicode.search(needle)
    return if (found.isEmpty()) {
        emptyList()
    } else {
        listOf(PickerSection(PickerHeading.Matches, found.map { it.toChoice() }))
    }
}

/** This emoji as the picker offers it. */
private fun UnicodeEmoji.toChoice(): EmojiChoice =
    EmojiChoice(emoji = emoji, url = null, name = name, skinTones = skinTones)
