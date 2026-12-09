package zone.thewired.droid.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.BuildConfig
import zone.thewired.droid.core.update.UpdateEnvironment
import zone.thewired.droid.core.update.installerOf

/** Describes the running copy of the app to the updater. */
@Module
@InstallIn(SingletonComponent::class)
object UpdateEnvironmentModule {
    /** The package, version and installer of this copy. */
    @Provides
    fun updateEnvironment(
        @ApplicationContext context: Context,
    ): UpdateEnvironment =
        UpdateEnvironment(
            packageName = context.packageName,
            versionCode = BuildConfig.VERSION_CODE,
            versionName = BuildConfig.VERSION_NAME,
            installerPackage = installerOf(context),
        )
}
