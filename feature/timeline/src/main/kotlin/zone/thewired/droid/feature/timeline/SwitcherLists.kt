package zone.thewired.droid.feature.timeline

import androidx.compose.runtime.Immutable
import zone.thewired.droid.core.protocol.session.TimelineList

/**
 * The reader's lists the switcher offers, as one stable value: Compose cannot tell that a plain [List]
 * never changes, so [TimelineHeader] takes this wrapper to skip redrawing when they are the same.
 */
@Immutable
internal data class SwitcherLists(
    /** The lists, in the order shown; the list is never changed after it is wrapped. */
    val items: List<TimelineList>,
)
