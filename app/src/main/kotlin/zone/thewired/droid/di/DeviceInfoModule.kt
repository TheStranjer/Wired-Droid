package zone.thewired.droid.di

import android.os.Build
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.BuildConfig
import zone.thewired.droid.feature.settings.DeviceInfo

/** Provides what the diagnostics say about the app and the phone it runs on. */
@Module
@InstallIn(SingletonComponent::class)
object DeviceInfoModule {
    /** The app version from the build, the Android release and the phone's maker and model. */
    @Provides
    fun deviceInfo(): DeviceInfo =
        DeviceInfo(
            appVersion = BuildConfig.VERSION_NAME,
            androidVersion = Build.VERSION.RELEASE,
            device = "${Build.MANUFACTURER} ${Build.MODEL}",
        )
}
