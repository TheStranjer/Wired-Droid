package zone.thewired.droid.core.ui.emoji

import androidx.compose.runtime.Immutable

/**
 * The names of the picker's tabs, as one stable value: Compose cannot tell that a plain [List] never changes, so
 * [PickerTabs] takes this wrapper to skip redrawing when they are the same.
 */
@Immutable
internal data class TabTitles(
    /** One name per section, in the order of the tabs; the list is never changed after it is wrapped. */
    val items: List<String>,
)
