package zone.thewired.droid.core.ui.post

import androidx.compose.runtime.Immutable
import zone.thewired.droid.core.model.ConnectedReason

/**
 * A post's reasons for being on the Connected timeline, as one stable value: Compose cannot tell that a plain
 * [List] never changes, so [ConnectedReasonLine] takes this wrapper to skip redrawing when they are the same.
 */
@Immutable
internal data class ConnectedReasons(
    /** The reasons, strongest first; the list is never changed after it is wrapped. */
    val items: List<ConnectedReason>,
)
