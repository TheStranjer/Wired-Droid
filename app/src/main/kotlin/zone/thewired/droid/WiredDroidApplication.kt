package zone.thewired.droid

import android.app.Application
import coil3.SingletonImageLoader
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.HiltAndroidApp
import zone.thewired.droid.di.ImageEntryPoint
import zone.thewired.droid.di.PushEntryPoint
import zone.thewired.droid.di.SettingsSyncEntryPoint

/** The application: the root of the Hilt object graph, and where the settings sync and push are started. */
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
            .fromApplication(this, PushEntryPoint::class.java)
            .pushRegistrar()
            .start()
    }
}
