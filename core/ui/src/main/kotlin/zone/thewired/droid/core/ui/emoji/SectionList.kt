package zone.thewired.droid.core.ui.emoji

import androidx.compose.runtime.Immutable

/**
 * The picker's sections, as one stable value: Compose cannot tell that a plain [List] never changes, so
 * [PickerTabs] takes this wrapper to skip redrawing when they are the same.
 */
@Immutable
internal data class SectionList(
    /** The sections, in the order drawn; the list is never changed after it is wrapped. */
    val items: List<PickerSection>,
)
