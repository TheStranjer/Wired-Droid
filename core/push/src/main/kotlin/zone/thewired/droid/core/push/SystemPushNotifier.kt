package zone.thewired.droid.core.push

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import zone.thewired.droid.core.protocol.session.PushNotice

/** The id of the notification channel push notices go to. */
private const val CHANNEL_ID = "push"

/**
 * A [PushNotifier] that posts to the Android notification manager. Tapping a notice opens the app at its
 * [PushTarget].
 */
internal class SystemPushNotifier(
    /** The application context the notifications are posted from. */
    private val context: Context,
) : PushNotifier {
    override fun show(
        notice: PushNotice,
        target: PushTarget,
    ) {
        val isAllowed =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        if (!isAllowed) return
        val manager = NotificationManagerCompat.from(context)
        createChannel(manager)
        // Two accounts' servers may hand out the same id, so the account is part of it.
        val id = "${target.account} ${notice.notificationId ?: notice.hashCode()}".hashCode()
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_wired)
                .setContentTitle(notice.title)
                .setContentText(notice.body)
                .setAutoCancel(true)
                .setContentIntent(opening(target = target, requestCode = id))
                .build()
        manager.notify(id, notification)
    }

    /** Declares the channel push notices go to; the system leaves an existing channel's settings as they are. */
    private fun createChannel(manager: NotificationManagerCompat) {
        manager.createNotificationChannel(
            NotificationChannelCompat
                .Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.push_channel_name))
                .build(),
        )
    }

    /**
     * What a tap does: opens the app at [target], or null when the app cannot be launched. Pending intents
     * that differ only in extras are one to the system, so each notification needs its own [requestCode].
     */
    private fun opening(
        target: PushTarget,
        requestCode: Int,
    ): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        launch.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
        )
        return PendingIntent.getActivity(
            context,
            requestCode,
            launch.putPushTarget(target),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
