package zone.thewired.droid.core.ui.emoji

import zone.thewired.droid.core.emoji.EmojiGroup
import zone.thewired.droid.core.emoji.UnicodeEmoji
import zone.thewired.droid.core.emoji.search
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.reactionName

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

    /** The emoji of one other instance. */
    data class Remote(
        /** The instance's domain. */
        val domain: String,
    ) : PickerHeading

    /** The Unicode emoji a search found, best first. */
    data object Matches : PickerHeading

    /** The emoji picked lately. */
    data object Recent : PickerHeading
}

/** One headed group of the picker. */
internal data class PickerSection(
    /** What the group is headed with. */
    val heading: PickerHeading,
    /** The emoji in the group, in the order they are drawn. */
    val choices: List<EmojiChoice>,
)

/**
 * The groups the picker draws. With a blank query, the [recent] picks come first, without the custom ones unless
 * [isCustomAllowed], nor the `shortcode@domain` ones unless [isRemoteAllowed]. Then the custom [emojis] (when
 * [isCustomAllowed]): those the server offers, whose shortcode or category contains the trimmed [query], one section
 * per category in first-seen order. Then, with a blank query, every one of [unicode] under its standard group; with a
 * query, one section of the Unicode emoji it finds, best first. Last, when both custom and remote are allowed, the
 * [remote] emoji whose shortcode or domain contains the query, one section per domain in first-seen order.
 */
internal fun pickerSections(
    emojis: List<CustomEmoji>,
    remote: List<CustomEmoji> = emptyList(),
    recent: List<EmojiChoice>,
    unicode: List<UnicodeEmoji>,
    query: String,
    isCustomAllowed: Boolean,
    isRemoteAllowed: Boolean = false,
): List<PickerSection> {
    val needle = query.trim()
    val used =
        if (needle.isEmpty()) {
            recentSections(recent = recent, isCustomAllowed = isCustomAllowed, isRemoteAllowed = isRemoteAllowed)
        } else {
            emptyList()
        }
    val custom = if (isCustomAllowed) customSections(emojis = emojis, needle = needle) else emptyList()
    val others =
        if (isCustomAllowed && isRemoteAllowed) remoteSections(remote = remote, needle = needle) else emptyList()
    return used + custom + unicodeSections(unicode = unicode, needle = needle) + others
}

/**
 * The section of the [recent] picks, custom ones only when [isCustomAllowed] and remote ones only when
 * [isRemoteAllowed]; none when nothing is left.
 */
private fun recentSections(
    recent: List<EmojiChoice>,
    isCustomAllowed: Boolean,
    isRemoteAllowed: Boolean,
): List<PickerSection> {
    val shown = recent.filter { (isCustomAllowed || it.url == null) && (isRemoteAllowed || '@' !in it.emoji) }
    return if (shown.isEmpty()) emptyList() else listOf(PickerSection(PickerHeading.Recent, shown))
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

/** Whether this emoji's shortcode or its instance's [domain] contains [needle]. */
private fun CustomEmoji.isFoundBy(
    needle: String,
    domain: String,
): Boolean = shortcode.contains(needle, ignoreCase = true) || domain.contains(needle, ignoreCase = true)

/** The [remote] emoji shown in the picker whose shortcode or domain contains [needle], by domain. */
private fun remoteSections(
    remote: List<CustomEmoji>,
    needle: String,
): List<PickerSection> =
    remote
        .asSequence()
        .filter { it.isVisibleInPicker }
        .mapNotNull { emoji -> emoji.domain?.let { it to emoji } }
        .filter { (domain, emoji) -> emoji.isFoundBy(needle = needle, domain = domain) }
        .groupBy(keySelector = { it.first }, valueTransform = { it.second })
        .map { (domain, group) ->
            PickerSection(
                heading = PickerHeading.Remote(domain),
                choices = group.map { EmojiChoice(emoji = it.reactionName, url = it.url) },
            )
        }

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
