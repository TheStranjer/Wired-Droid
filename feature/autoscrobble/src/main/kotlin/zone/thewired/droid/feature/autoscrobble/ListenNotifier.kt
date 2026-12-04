package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.data.listens.PendingListen

/** Shows and removes the notifications that ask the reader to check a listen or to pick a player. */
internal interface ListenNotifier {
    /** Shows [listen] as waiting to be checked. */
    fun show(listen: PendingListen)

    /** Removes the notification of the listen [id], if shown. */
    fun cancel(id: String)

    /** Shows that players compete and the reader should pick one. */
    fun showChoice()

    /** Removes the notification of [showChoice], if shown. */
    fun cancelChoice()
}
