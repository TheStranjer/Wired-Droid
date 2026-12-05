package zone.thewired.droid.feature.notifications

import androidx.compose.runtime.Immutable

/**
 * The follow requests answered so far, as one stable value: Compose cannot tell that a plain [Map] never
 * changes, so [NotificationsScreen] and [FollowRequestsScreen] take this wrapper to skip redrawing when they are
 * the same.
 */
@Immutable
internal data class FollowAnswers(
    /** The answers by the id of the account that asked; the map is never changed after it is wrapped. */
    val byAccount: Map<String, FollowAnswer> = emptyMap(),
)
