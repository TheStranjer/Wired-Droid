package zone.thewired.droid.core.push

import zone.thewired.droid.core.protocol.session.PushNotice

/** Shows a push notice to the person. */
public fun interface PushNotifier {
    /** Posts [notice] as a system notification, when notifications are allowed; tapping it opens [target]. */
    public fun show(
        notice: PushNotice,
        target: PushTarget,
    )
}
