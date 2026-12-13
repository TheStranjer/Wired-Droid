package zone.thewired.droid.feature.admin.config

import androidx.compose.runtime.Immutable

/**
 * Some config tabs, as one stable value: Compose cannot tell that a plain [List] never changes, so [ConfigScreen]
 * takes this wrapper to skip redrawing when they are the same.
 */
@Immutable
internal data class ConfigTabList(
    /** The tabs, in order; the list is never changed after it is wrapped. */
    val items: List<ConfigTab>,
)
