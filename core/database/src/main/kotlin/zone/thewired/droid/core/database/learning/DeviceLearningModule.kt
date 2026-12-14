package zone.thewired.droid.core.database.learning

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the on-device learning database and its DAO. */
@Module
@InstallIn(SingletonComponent::class)
internal object DeviceLearningModule {
    /** The name of the database file in the app's database directory. */
    private const val DATABASE_FILE = "device-learning.db"

    /** The learning database; never dropped to change its schema, since no server holds a copy. */
    @Provides
    @Singleton
    fun deviceLearningDatabase(
        @ApplicationContext context: Context,
    ): DeviceLearningDatabase =
        Room
            .databaseBuilder(context, DeviceLearningDatabase::class.java, DATABASE_FILE)
            .build()

    /** The stored impressions. */
    @Provides
    fun deviceImpressionDao(database: DeviceLearningDatabase): DeviceImpressionDao = database.deviceImpressionDao()
}
