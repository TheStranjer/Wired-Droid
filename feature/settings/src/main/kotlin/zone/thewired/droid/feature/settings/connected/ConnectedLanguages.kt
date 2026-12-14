package zone.thewired.droid.feature.settings.connected

import java.util.Locale

/** The most languages Wired keeps for one reader. */
internal const val MAX_LANGUAGES = 20

/** Every ISO 639-1 language code, sorted. */
private val ISO_LANGUAGES: List<String> = Locale.getISOLanguages().sorted()

/**
 * The languages the picker offers, in order and without repeats: the [kept] ones, the device's
 * [deviceLanguages], then every ISO 639-1 language.
 */
internal fun connectedLanguageChoices(
    kept: List<String>,
    deviceLanguages: List<String>,
): List<String> =
    (kept.asSequence() + deviceLanguages + ISO_LANGUAGES)
        .map { it.lowercase(Locale.ROOT) }
        .filter { it.isNotBlank() }
        .distinct()
        .toList()

/** The name of the language [code] in that language, e.g. `Deutsch` for `de`; the code when it has none. */
internal fun languageName(code: String): String {
    val locale = Locale.forLanguageTag(code)
    return locale.getDisplayLanguage(locale).ifBlank { code }
}
