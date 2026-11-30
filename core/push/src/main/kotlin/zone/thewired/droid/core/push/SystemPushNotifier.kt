package zone.thewired.droid.core.push

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import zone.thewired.droid.core.protocol.session.PushNotice

/** The id of the notification channel push notices go to. */
private const val CHANNEL_ID = "push"

/** A [PushNotifier] that posts to the Android notification manager. */
internal class SystemPushNotifier(
    /** The application context the notifications are posted from. */
    private val context: Context,
) : PushNotifier {
    override fun show(notice: PushNotice) {
        val isAllowed =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        if (!isAllowed) return
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannelCompat
                .Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.push_channel_name))
                .build(),
        )
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val pending = launch?.let { PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE) }
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_wired)
                .setContentTitle(notice.title)
                .setContentText(notice.body)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build()
        manager.notify(notice.notificationId?.hashCode() ?: notice.hashCode(), notification)
    }
}
