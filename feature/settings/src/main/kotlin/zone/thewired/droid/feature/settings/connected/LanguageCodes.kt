package zone.thewired.droid.feature.settings.connected

import androidx.compose.runtime.Immutable

/**
 * Language codes as one stable value: Compose cannot tell that a plain [List] never changes, so the language
 * picker takes this wrapper to skip redrawing when they are the same.
 */
@Immutable
internal data class LanguageCodes(
    /** The codes, in order; the list is never changed after it is wrapped. */
    val codes: List<String>,
)
