package zone.thewired.droid.feature.admin

import androidx.compose.runtime.Immutable

/**
 * Some of the admin panel's sections, as one stable value: Compose cannot tell that a plain [List] never
 * changes, so [AdminHomeRoute] and [AdminHomeScreen] take this wrapper to skip redrawing when they are the same.
 */
@Immutable
public data class AdminSections(
    /** The sections; the list is never changed after it is wrapped. */
    public val items: List<AdminSection>,
)
