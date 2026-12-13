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

/**
 * Two texts read together: a Tuple or two-item Items of Texts, one Text with a blank second, or Empty as two blanks;
 * null otherwise.
 */
internal fun ConfigValue.pairOrNull(): Pair<String, String>? =
    when (this) {
        is ConfigValue.Text -> text to ""

        ConfigValue.Empty -> "" to ""

        is ConfigValue.Tuple -> items.twoTextsOrNull()

        is ConfigValue.Items -> items.twoTextsOrNull()

        is ConfigValue.Whole,
        is ConfigValue.Decimal,
        is ConfigValue.Flag,
        is ConfigValue.Keyword,
        is ConfigValue.Dictionary,
        -> null
    }

/** The entries of a PairList: each a Text (blank second) or a pair; Empty is empty; null when any entry is neither. */
internal fun ConfigValue.pairsOrNull(): List<Pair<String, String>>? =
    when (this) {
        is ConfigValue.Items -> items.allPairsOrNull()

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

/**
 * The rate: null window means unlimited; [ConfigRate.signedIn] is set when signed-in users have their own limit.
 * A server that spells tuples as plain lists sends Items where a Tuple is meant, so both read.
 */
internal fun ConfigValue.rateOrNull(): ConfigRate? =
    when (this) {
        ConfigValue.Empty -> ConfigRate(everyone = null)

        is ConfigValue.Tuple -> limitOrNull()?.let { ConfigRate(everyone = it) }

        is ConfigValue.Items -> listedRateOrNull()

        is ConfigValue.Text,
        is ConfigValue.Whole,
        is ConfigValue.Decimal,
        is ConfigValue.Flag,
        is ConfigValue.Keyword,
        is ConfigValue.Dictionary,
        -> null
    }

/**
 * The text entries of a Keyword or Dictionary; Empty and an empty Items (the server's `[]`) are empty; null when any
 * value is not Text.
 */
internal fun ConfigValue.entriesOrNull(): List<Pair<String, String>>? =
    when (this) {
        is ConfigValue.Keyword -> entries.textEntriesOrNull()

        is ConfigValue.Dictionary -> entries.textEntriesOrNull()

        ConfigValue.Empty -> emptyList()

        is ConfigValue.Items -> if (items.isEmpty()) emptyList() else null

        is ConfigValue.Text,
        is ConfigValue.Whole,
        is ConfigValue.Decimal,
        is ConfigValue.Flag,
        is ConfigValue.Tuple,
        -> null
    }
