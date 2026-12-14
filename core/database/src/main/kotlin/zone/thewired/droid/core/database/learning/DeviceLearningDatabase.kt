package zone.thewired.droid.core.database.learning

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * What the phone learns about the reader, kept apart from the timeline cache so a cache schema change never wipes
 * it. A future schema change of this database must add a real `Migration`.
 */
@Database(entities = [DeviceImpressionEntity::class], version = 1, exportSchema = false)
public abstract class DeviceLearningDatabase : RoomDatabase() {
    /** The impressions the ranking model learns from. */
    public abstract fun deviceImpressionDao(): DeviceImpressionDao
}
