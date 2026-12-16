package zone.thewired.droid.core.emoji

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/** The code points of the five skin-tone modifiers, lightest first. */
private val SKIN_TONE_MODIFIERS = 0x1F3FB..0x1F3FF

/** One entry of the bundled emoji data. */
@Serializable
internal data class EmojibaseEntry(
    /** The code points, dash-separated, as the shortcodes file keys them. */
    val hexcode: String,
    /** The English name. */
    val label: String,
    /** The emoji as text. */
    val unicode: String,
    /** The group's number, absent for regional indicators and components. */
    val group: Int? = null,
    /** The position in the standard order. */
    val order: Int = Int.MAX_VALUE,
    /** The search words. */
    val tags: List<String> = emptyList(),
    /** The skin-tone variants. */
    val skins: List<EmojibaseSkin> = emptyList(),
)

/** One skin-tone variant of an entry. */
@Serializable
internal data class EmojibaseSkin(
    /** The variant as text. */
    val unicode: String,
)

/** Reads the data files: [emojiJson] as the entries, [shortcodesJson] as hexcode to one name or a list of names. */
internal fun parseEmoji(
    emojiJson: String,
    shortcodesJson: String,
): List<UnicodeEmoji> {
    val json = Json { ignoreUnknownKeys = true }
    val shortcodes =
        json
            .decodeFromString<Map<String, JsonElement>>(shortcodesJson)
            .mapValues { (_, names) -> namesOf(names) }
    return json
        .decodeFromString<List<EmojibaseEntry>>(emojiJson)
        .asSequence()
        .sortedBy { it.order }
        .mapNotNull { entry -> entry.toEmoji(shortcodes[entry.hexcode].orEmpty()) }
        .toList()
}

/** The names in [element], which is either one name or a list of them. */
private fun namesOf(element: JsonElement): List<String> =
    if (element is JsonArray) {
        element.jsonArray.map { it.jsonPrimitive.content }
    } else {
        listOf(element.jsonPrimitive.content)
    }

/** This entry as an emoji found by [shortcodes], or null when it is in none of the groups. */
private fun EmojibaseEntry.toEmoji(shortcodes: List<String>): UnicodeEmoji? {
    val emojiGroup = group?.let(::groupAt) ?: return null
    return UnicodeEmoji(
        emoji = unicode,
        name = label,
        group = emojiGroup,
        keywords = tags,
        shortcodes = shortcodes,
        skinTones =
            skins
                .asSequence()
                .map { it.unicode }
                .filter(::isSingleTone)
                .toList(),
    )
}

/**
 * Whether [variant] wears one skin tone throughout. Emoji of two people also list every mixed pair of tones, which
 * are left out so that each emoji offers the five tones and no more.
 */
private fun isSingleTone(variant: String): Boolean =
    variant
        .codePoints()
        .filter { it in SKIN_TONE_MODIFIERS }
        .distinct()
        .count() == 1L
