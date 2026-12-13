package zone.thewired.droid.feature.admin.config

import zone.thewired.droid.core.protocol.admin.ConfigValue

/** The switch's state; Empty reads as off; null for any other shape. */
internal fun ConfigValue.flagOrNull(): Boolean? =
    when (this) {
        is ConfigValue.Flag -> isOn

        ConfigValue.Empty -> false

        is ConfigValue.Text,
        is ConfigValue.Whole,
        is ConfigValue.Decimal,
        is ConfigValue.Items,
        is ConfigValue.Tuple,
        is ConfigValue.Keyword,
        is ConfigValue.Dictionary,
        -> null
    }

/** The whole number; null for any other shape. */
internal fun ConfigValue.wholeOrNull(): Long? =
    when (this) {
        is ConfigValue.Whole -> number

        is ConfigValue.Text,
        is ConfigValue.Decimal,
        is ConfigValue.Flag,
        is ConfigValue.Items,
        is ConfigValue.Tuple,
        is ConfigValue.Keyword,
        is ConfigValue.Dictionary,
        ConfigValue.Empty,
        -> null
    }

/** The number, a Whole read as a Decimal; null for any other shape. */
internal fun ConfigValue.decimalOrNull(): Double? =
    when (this) {
        is ConfigValue.Decimal -> number

        is ConfigValue.Whole -> number.toDouble()

        is ConfigValue.Text,
        is ConfigValue.Flag,
        is ConfigValue.Items,
        is ConfigValue.Tuple,
        is ConfigValue.Keyword,
        is ConfigValue.Dictionary,
        ConfigValue.Empty,
        -> null
    }

/** The text; Empty reads as ""; null for any other shape. */
internal fun ConfigValue.textOrNull(): String? =
    when (this) {
        is ConfigValue.Text -> text

        ConfigValue.Empty -> ""

        is ConfigValue.Whole,
        is ConfigValue.Decimal,
        is ConfigValue.Flag,
        is ConfigValue.Items,
        is ConfigValue.Tuple,
        is ConfigValue.Keyword,
        is ConfigValue.Dictionary,
        -> null
    }

/** The texts of Items whose every item is Text; Empty reads as an empty list; null otherwise. */
internal fun ConfigValue.textsOrNull(): List<String>? =
    when (this) {
        is ConfigValue.Items -> allTextsOrNull()

        ConfigValue.Empty -> emptyList()

        is ConfigValue.Text,
        is ConfigValue.Whole,
        is ConfigValue.Decimal,
        is ConfigValue.Flag,
        is ConfigValue.Tuple,
        is ConfigValue.Keyword,
        is ConfigValue.Dictionary,
        -> null
    }

/** The texts of these items, or null when one of them is not a Text. */
private fun ConfigValue.Items.allTextsOrNull(): List<String>? {
    val texts = items.filterIsInstance<ConfigValue.Text>()
    if (texts.size != items.size) return null
    return texts.map { it.text }
}
