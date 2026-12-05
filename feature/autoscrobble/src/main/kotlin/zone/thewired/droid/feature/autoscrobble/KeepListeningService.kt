package zone.thewired.droid.feature.autoscrobble

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.ServiceCompat

/** A foreground service that does nothing but keep the process alive, so the media listener is not killed. */
public class KeepListeningService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    // ServiceCompat drops the type on SDK versions that don't know it.
    @SuppressLint("InlinedApi")
    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        ServiceCompat.startForeground(
            this,
            KEEP_LISTENING_NOTIFICATION_ID,
            keepListeningNotification(this),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
        return START_STICKY
    }
}
