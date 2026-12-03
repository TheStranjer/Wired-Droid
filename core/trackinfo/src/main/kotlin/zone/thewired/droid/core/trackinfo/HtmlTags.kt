package zone.thewired.droid.core.trackinfo

/** The base of a hexadecimal character reference. */
private const val HEX_RADIX = 16

/** A `<meta>` or `<link>` tag: its name, then the text of its attributes. */
private val TAG = Regex("""<(meta|link)\b([^>]*)>""", RegexOption.IGNORE_CASE)

/** One attribute of a tag: its name, then a double-quoted, single-quoted or unquoted value. */
private val ATTRIBUTE = Regex("""([\w:.-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'>/]+))""")

/** The character references that are decoded: a few named ones and the numeric ones. */
private val ENTITY = Regex("""&(amp|quot|apos|lt|gt|#\d+|#[xX][0-9a-fA-F]+);""")

/** What each named reference of [ENTITY] stands for. */
private val NAMED_ENTITIES = mapOf("amp" to "&", "quot" to """"""", "apos" to "'", "lt" to "<", "gt" to ">")

/**
 * The attributes of each [tag] (`meta` or `link`) in [html], in page order, by lowercased name and with their
 * character references decoded.
 */
internal fun tagAttributes(
    html: String,
    tag: String,
): Sequence<Map<String, String>> =
    TAG
        .findAll(html)
        .filter { it.groupValues[1].equals(other = tag, ignoreCase = true) }
        .map { attributesOf(it.groupValues[2]) }

/** The attributes written in [text], the inside of a tag. */
private fun attributesOf(text: String): Map<String, String> =
    ATTRIBUTE.findAll(text).associate { match ->
        // Only one of the three value groups matches; the others are empty.
        val value = match.groupValues.drop(2).joinToString(separator = "")
        match.groupValues[1].lowercase() to decodeEntities(value)
    }

/** [text] with its character references decoded; unknown ones stay as they are. */
private fun decodeEntities(text: String): String =
    ENTITY.replace(input = text) { match -> decodeEntity(match.groupValues[1]) ?: match.value }

/** What the reference [entity] (without `&` and `;`) stands for, or null when it names no character. */
private fun decodeEntity(entity: String): String? {
    if (!entity.startsWith('#')) return NAMED_ENTITIES[entity]
    val digits = entity.drop(1)
    val isHex = digits.startsWith(prefix = "x", ignoreCase = true)
    val code = if (isHex) digits.drop(1).toIntOrNull(HEX_RADIX) else digits.toIntOrNull()
    return code?.takeIf { Character.isValidCodePoint(it) }?.let { Character.toChars(it).concatToString() }
}
