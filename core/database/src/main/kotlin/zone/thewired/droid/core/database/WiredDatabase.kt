package zone.thewired.droid.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * The app's Room database: the timeline cache and the posts seen. Its schema is not exported: on a version change
 * it is rebuilt.
 */
@Database(
    entities = [TimelinePostEntity::class, TimelineCursorEntity::class, SeenPostEntity::class],
    version = 3,
    exportSchema = false,
)
public abstract class WiredDatabase : RoomDatabase() {
    /** The cached timelines. */
    public abstract fun timelineDao(): TimelineDao

    /** Pages through the cached timelines. */
    public abstract fun timelinePagingDao(): TimelinePagingDao

    /** The posts each account has seen. */
    public abstract fun seenPostDao(): SeenPostDao
}
