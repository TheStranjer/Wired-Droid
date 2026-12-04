package zone.thewired.droid.core.data.notifications

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Binds the one eviction routine. */
@Module
@InstallIn(SingletonComponent::class)
internal interface NotificationsModule {
    /** [DisplayedNotifications] evicts. */
    @Binds
    fun eviction(displayed: DisplayedNotifications): NotificationEviction
}
