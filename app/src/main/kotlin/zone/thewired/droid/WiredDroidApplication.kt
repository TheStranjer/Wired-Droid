package zone.thewired.droid

import android.app.Application
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.HiltAndroidApp
import zone.thewired.droid.di.SettingsSyncEntryPoint

/** The application: the root of the Hilt object graph, and where the settings sync is started. */
@HiltAndroidApp
class WiredDroidApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        EntryPointAccessors
            .fromApplication(this, SettingsSyncEntryPoint::class.java)
            .settingsSync()
            .start()
    }
}
