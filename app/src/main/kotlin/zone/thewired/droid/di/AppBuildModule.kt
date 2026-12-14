package zone.thewired.droid.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.BuildConfig
import zone.thewired.droid.core.data.AppBuild

/** Provides the running app's build to the data layer. */
@Module
@InstallIn(SingletonComponent::class)
object AppBuildModule {
    /** The versionCode from the build. */
    @Provides
    fun appBuild(): AppBuild = AppBuild(versionCode = BuildConfig.VERSION_CODE)
}
