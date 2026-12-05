package zone.thewired.droid.feature.autoscrobble

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/** The id of [KeepListeningService]'s notification. */
internal const val KEEP_LISTENING_NOTIFICATION_ID = 7301

/** The id of the notification channel [KeepListeningService]'s notification goes to. */
private const val KEEP_LISTENING_CHANNEL = "keep_listening"

/** The lasting, silent notification of [KeepListeningService], which opens the app; creates its channel. */
internal fun keepListeningNotification(context: Context): Notification {
    NotificationManagerCompat.from(context).createNotificationChannel(
        NotificationChannelCompat
            .Builder(KEEP_LISTENING_CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName(context.getString(R.string.autoscrobble_keep_channel))
            .build(),
    )
    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
    val pending = launch?.let { PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE) }
    return NotificationCompat
        .Builder(context, KEEP_LISTENING_CHANNEL)
        .setSmallIcon(R.drawable.ic_stat_listen)
        .setContentTitle(context.getString(R.string.autoscrobble_keep_title))
        .setContentText(context.getString(R.string.autoscrobble_keep_text))
        .setOngoing(true)
        .setSilent(true)
        .setContentIntent(pending)
        .build()
}
