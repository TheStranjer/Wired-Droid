package zone.thewired.droid.place

import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.timeline.HomeMarkerSync
import zone.thewired.droid.core.data.timeline.TimelineAnchors
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.TimelineKeyOrder
import zone.thewired.droid.core.model.isNewer
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.feature.timeline.HOME_CACHE_KEY
import javax.inject.Inject

/** What [ReadingPlaceSync] reads: the accounts, their servers and the places this device knows. */
data class ReadingPlaceSources
    @Inject
    constructor(
        /** Says which account is active. */
        val accounts: AccountRepository,
        /** Opens the active account's session. */
        val sessions: SessionProvider,
        /** The server's home marker, the versions dealt with and the way to the home screen. */
        val markers: HomeMarkerSync,
        /** Where the reader was on this device. */
        val anchors: TimelineAnchors,
        /** The unread badge, which follows the notifications marker. */
        val unread: UnreadNotifications,
    )

/**
 * The home marker of [account] when it is ahead of this device's place and not dealt with yet, else null. What was
 * found is noted through [debug].
 */
internal suspend fun ReadingPlaceSources.newerMarker(
    account: AccountKey,
    debug: (String) -> Unit,
): Marker? {
    val marker = markers.marker(account) ?: return null
    val local = anchors.anchor(account = account, timeline = HOME_CACHE_KEY)
    val isAhead = TimelineKeyOrder.isNewer(key = marker.lastReadId, than = local)
    val isHandled = markers.handled.version(account) == marker.version
    debug("marker version ${marker.version}: ahead $isAhead, handled $isHandled")
    return marker.takeIf { isAhead && !isHandled }
}
