package zone.thewired.droid.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the database and its DAOs. */
@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    /** The name of the database file in the app's database directory. */
    private const val DATABASE_FILE = "wired.db"

    /** The app's database; dropped and rebuilt when its version changes, since it only caches. */
    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
    ): WiredDatabase =
        Room
            .databaseBuilder(context, WiredDatabase::class.java, DATABASE_FILE)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    /** The cached timelines. */
    @Provides
    fun timelineDao(database: WiredDatabase): TimelineDao = database.timelineDao()

    /** The posts each account has seen. */
    @Provides
    fun seenPostDao(database: WiredDatabase): SeenPostDao = database.seenPostDao()
}
