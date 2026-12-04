package zone.thewired.droid.push

import android.content.Intent
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import zone.thewired.droid.core.push.PushTarget
import zone.thewired.droid.core.push.pushTarget
import zone.thewired.droid.navigation.Notifications
import zone.thewired.droid.navigation.Profile
import zone.thewired.droid.navigation.Thread

/** The push notification the person tapped that the app has not opened yet. */
internal class PendingPushTarget {
    /** The target waiting to be opened, or null. */
    private val target = MutableStateFlow<PushTarget?>(null)

    /** The target waiting to be opened, or null. */
    val current: StateFlow<PushTarget?> = target.asStateFlow()

    /** Takes the target [intent] carries; an intent without one leaves the waiting target as it is. */
    fun receive(intent: Intent) {
        intent.pushTarget()?.let { target.value = it }
    }

    /** Forgets the waiting target once it was opened. */
    fun opened() {
        target.value = null
    }
}

/** The screen [this] opens: the post's thread, else the profile, else the account's notifications. */
internal fun PushTarget.destination(): NavKey =
    postId?.let { Thread(account = account, postId = it) }
        ?: accountId?.let { Profile(account = account, accountId = it) }
        ?: Notifications(account = account)
