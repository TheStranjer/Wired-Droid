package zone.thewired.droid.feature.notifications

import androidx.compose.runtime.Immutable

/**
 * The filters the reader can pick, as one stable value: Compose cannot tell that a plain [List] never
 * changes, so [NotificationFilterChips] takes this wrapper to skip redrawing when they are the same.
 */
@Immutable
internal data class FilterChoices(
    /** The filters, in the order shown; the list is never changed after it is wrapped. */
    val items: List<NotificationFilter>,
)
