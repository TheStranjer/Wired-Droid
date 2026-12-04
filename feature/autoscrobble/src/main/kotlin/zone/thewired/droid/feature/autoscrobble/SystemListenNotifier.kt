package zone.thewired.droid.feature.autoscrobble

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import zone.thewired.droid.core.data.listens.PendingListen

/** The id of the notification channel listens to check go to. */
private const val CHANNEL_ID = "listens"

/** The tag of the notification that asks for a player; it keeps it apart from the listens' ids, which are hashes. */
private const val CHOICE_TAG = "player-choice"

/** The id of the notification that asks for a player, under [CHOICE_TAG]. */
private const val CHOICE_ID = 0

/** A [ListenNotifier] that posts to the Android notification manager. */
internal class SystemListenNotifier(
    /** The application context the notifications are posted from. */
    private val context: Context,
) : ListenNotifier {
    override fun show(listen: PendingListen) {
        post(
            tag = null,
            id = listen.id.hashCode(),
            title = context.getString(R.string.autoscrobble_check_title),
            text = textOf(listen),
        )
    }

    override fun cancel(id: String) {
        NotificationManagerCompat.from(context).cancel(id.hashCode())
    }

    override fun showChoice() {
        post(
            tag = CHOICE_TAG,
            id = CHOICE_ID,
            title = context.getString(R.string.autoscrobble_choice_notification_title),
            text = context.getString(R.string.autoscrobble_choice_notification_text),
        )
    }

    override fun cancelChoice() {
        NotificationManagerCompat.from(context).cancel(CHOICE_TAG, CHOICE_ID)
    }

    /** Posts a notification under [tag] and [id] that opens the app, if the reader allows notifications. */
    private fun post(
        tag: String?,
        id: Int,
        title: String,
        text: String,
    ) {
        val isAllowed =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        if (!isAllowed) return
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannelCompat
                .Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(context.getString(R.string.autoscrobble_channel_name))
                .build(),
        )
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val pending = launch?.let { PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE) }
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_listen)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
        manager.notify(tag, id, notification)
    }

    /** What the notification says about [listen]: its title, and its artist when there is one. */
    private fun textOf(listen: PendingListen): String {
        val draft = listen.draft
        return if (draft.artist.isNotBlank()) {
            context.getString(R.string.autoscrobble_check_text, draft.title, draft.artist)
        } else {
            draft.title
        }
    }
}
