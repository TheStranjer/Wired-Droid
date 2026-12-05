package zone.thewired.droid.feature.compose

import java.util.Locale

/** Every ISO 639-1 language code, sorted. */
private val ISO_LANGUAGES: List<String> = Locale.getISOLanguages().sorted()

/**
 * The languages the picker offers, in order and without repeats: the account's [default], the device's
 * [deviceLanguages], then every ISO 639-1 language.
 */
internal fun languageChoices(
    default: String?,
    deviceLanguages: List<String>,
): List<String> =
    (listOfNotNull(default) + deviceLanguages + ISO_LANGUAGES)
        .asSequence()
        .map { it.lowercase(Locale.ROOT) }
        .filter { it.isNotBlank() }
        .distinct()
        .toList()

/** The name of the language [code] in that language, e.g. `Deutsch` for `de`; the code when it has none. */
internal fun languageName(code: String): String {
    val locale = Locale.forLanguageTag(code)
    return locale.getDisplayLanguage(locale).ifBlank { code }
}
