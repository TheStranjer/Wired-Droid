package zone.thewired.droid.core.database

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query

/** Pages through the cached timelines. */
@Dao
public interface TimelinePagingDao {
    /** The cached posts of [timeline] read as [account], newest first; invalidated whenever the table changes. */
    @Query("SELECT * FROM timeline_posts WHERE account = :account AND timeline = :timeline ORDER BY position ASC")
    public fun pagingSource(
        account: String,
        timeline: String,
    ): PagingSource<Int, TimelinePostEntity>
}
