package zone.thewired.droid.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

/** The app's Room database: the timeline cache. Its schema is not exported: on a version change it is rebuilt. */
@Database(entities = [TimelinePostEntity::class, TimelineCursorEntity::class], version = 2, exportSchema = false)
public abstract class WiredDatabase : RoomDatabase() {
    /** The cached timelines. */
    public abstract fun timelineDao(): TimelineDao

    /** Pages through the cached timelines. */
    public abstract fun timelinePagingDao(): TimelinePagingDao
}
