package zone.thewired.droid

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import coil3.SingletonImageLoader
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.HiltAndroidApp
import zone.thewired.droid.di.ImageEntryPoint
import zone.thewired.droid.di.PushEntryPoint
import zone.thewired.droid.di.RefreshEntryPoint
import zone.thewired.droid.di.ServerRefreshEntryPoint
import zone.thewired.droid.di.SettingsSyncEntryPoint
import zone.thewired.droid.feature.autoscrobble.AutoScrobbleEntryPoint

/**
 * The application: the root of the Hilt object graph, where the settings sync, the server
 * refresh, push, the auto-scrobble prompts and its status log are started, and where the
 * return-to-front watch is attached.
 */
@HiltAndroidApp
class WiredDroidApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val images = EntryPointAccessors.fromApplication(this, ImageEntryPoint::class.java).imageLoader()
        SingletonImageLoader.setSafe { images }
        EntryPointAccessors
            .fromApplication(this, SettingsSyncEntryPoint::class.java)
            .settingsSync()
            .start()
        EntryPointAccessors
            .fromApplication(this, ServerRefreshEntryPoint::class.java)
            .serverRefresh()
            .start()
        EntryPointAccessors
            .fromApplication(this, PushEntryPoint::class.java)
            .pushRegistrar()
            .start()
        EntryPointAccessors
            .fromApplication(this, AutoScrobbleEntryPoint::class.java)
            .listenPrompts()
            .start()
        EntryPointAccessors
            .fromApplication(this, AutoScrobbleEntryPoint::class.java)
            .statusLog()
            .start()
        val refresh = EntryPointAccessors.fromApplication(this, RefreshEntryPoint::class.java)
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            ResumeObserver(
                watch = refresh.resumeWatch(),
                markers = refresh.homeMarkerSync(),
                places = refresh.readingPlaceSync(),
                listeners =
                    EntryPointAccessors
                        .fromApplication(this, AutoScrobbleEntryPoint::class.java)
                        .listenerRecovery(),
                keeper =
                    EntryPointAccessors
                        .fromApplication(this, AutoScrobbleEntryPoint::class.java)
                        .keepListening(),
                trainer = refresh.deviceTrainer(),
            ),
        )
    }
}
