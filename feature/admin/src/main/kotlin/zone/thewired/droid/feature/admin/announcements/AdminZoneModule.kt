package zone.thewired.droid.feature.admin.announcements

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId

/** Provides the time zone the admin screens read and write times in. */
@Module
@InstallIn(SingletonComponent::class)
internal object AdminZoneModule {
    /** The phone's time zone. */
    @Provides
    fun zone(): ZoneId = ZoneId.systemDefault()
}
