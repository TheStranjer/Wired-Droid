package zone.thewired.droid.core.push

import android.content.Intent
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Notification

/** The extra that holds the account's storage key. */
private const val EXTRA_ACCOUNT = "zone.thewired.droid.push.ACCOUNT"

/** The extra that holds the post's id. */
private const val EXTRA_POST = "zone.thewired.droid.push.POST"

/** The extra that holds the profile's account id. */
private const val EXTRA_PROFILE = "zone.thewired.droid.push.PROFILE"

/** What a tapped push notification opens: a post, else a profile, else the notifications, as [account]. */
public data class PushTarget(
    /** The storage key of the account the notification belongs to. */
    val account: String,
    /** The server's id for the post the notification is about, or null. */
    val postId: String?,
    /** The server's id for the account that acted, or null. */
    val accountId: String?,
)

/** Where tapping [this], a notification of [account], leads: its post, else who acted. */
public fun Notification.pushTarget(account: AccountKey): PushTarget =
    PushTarget(account = account.storageKey, postId = post?.id, accountId = this.account.id)

/** Writes [target] into this intent's extras. */
public fun Intent.putPushTarget(target: PushTarget): Intent =
    putExtra(EXTRA_ACCOUNT, target.account)
        .putExtra(EXTRA_POST, target.postId)
        .putExtra(EXTRA_PROFILE, target.accountId)

/** The push target in this intent's extras, or null when it carries none. */
public fun Intent.pushTarget(): PushTarget? {
    val account = getStringExtra(EXTRA_ACCOUNT) ?: return null
    return PushTarget(
        account = account,
        postId = getStringExtra(EXTRA_POST),
        accountId = getStringExtra(EXTRA_PROFILE),
    )
}
