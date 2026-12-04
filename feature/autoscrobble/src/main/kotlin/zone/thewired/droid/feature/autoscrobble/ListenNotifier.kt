package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.data.listens.PendingListen

/** Shows and removes the notification that asks the reader to check a listen. */
internal interface ListenNotifier {
    /** Shows [listen] as waiting to be checked. */
    fun show(listen: PendingListen)

    /** Removes the notification of the listen [id], if shown. */
    fun cancel(id: String)
}
