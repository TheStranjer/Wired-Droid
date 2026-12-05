package zone.thewired.droid.feature.autoscrobble

import android.content.ComponentName
import android.media.session.MediaSessionManager
import android.service.notification.NotificationListenerService
import dagger.hilt.android.EntryPointAccessors
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink

/** The notification listener the system binds when the reader grants notification access; it reads media sessions. */
public class NowPlayingListener : NotificationListenerService() {
    /** What the watcher reports to, from the app's object graph. */
    private val sink: PlaySnapshotSink by lazy { entryPoint().snapshotSink() }

    /** The log, from the app's object graph. */
    private val log: LogSink by lazy { entryPoint().logSink() }

    /** Where this service reports whether it is bound, from the app's object graph. */
    private val connection: ListenerConnection by lazy { entryPoint().listenerConnection() }

    /** The watcher while connected, else null. */
    private var watcher: MediaSessionWatcher? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        connection.markConnected()
        log.log(level = LogLevel.Info, tag = NOW_PLAYING_TAG, message = "listener connected")
        val manager = getSystemService(MediaSessionManager::class.java)
        val component = ComponentName(this, NowPlayingListener::class.java)
        val sessions = PlatformActiveSessions(manager = manager, component = component)
        val connected = MediaSessionWatcher(sessions = sessions, sink = sink, log = log)
        watcher = connected
        connected.start()
    }

    override fun onListenerDisconnected() {
        connection.markDisconnected()
        log.log(level = LogLevel.Warn, tag = NOW_PLAYING_TAG, message = "listener disconnected; rebind requested")
        watcher?.stop()
        watcher = null
        // Doze or a battery saver may have dropped the binding; ask the system for it again.
        requestRebind(ComponentName(this, NowPlayingListener::class.java))
        super.onListenerDisconnected()
    }

    /** The entry point into the app's object graph. */
    private fun entryPoint(): AutoScrobbleEntryPoint =
        EntryPointAccessors.fromApplication(applicationContext, AutoScrobbleEntryPoint::class.java)
}
