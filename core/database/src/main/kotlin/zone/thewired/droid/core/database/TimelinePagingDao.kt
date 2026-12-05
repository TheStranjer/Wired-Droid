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

    /** Remembers [postKey] as the post at the top of the screen in [timeline] read as [account]; null means its top. */
    @Query("UPDATE timeline_cursors SET anchorKey = :postKey WHERE account = :account AND timeline = :timeline")
    public suspend fun saveAnchor(
        account: String,
        timeline: String,
        postKey: String?,
    )

    /** The post remembered at the top of the screen in [timeline] read as [account], or null for its top. */
    @Query("SELECT anchorKey FROM timeline_cursors WHERE account = :account AND timeline = :timeline")
    public suspend fun anchor(
        account: String,
        timeline: String,
    ): String?

    /** How many saved posts of [timeline] read as [account] are newer than the remembered one; 0 when there is none. */
    @Query(
        "SELECT COUNT(*) FROM timeline_posts WHERE account = :account AND timeline = :timeline AND position < " +
            "(SELECT p.position FROM timeline_posts p JOIN timeline_cursors c " +
            "ON c.account = p.account AND c.timeline = p.timeline AND c.anchorKey = p.postId " +
            "WHERE c.account = :account AND c.timeline = :timeline)",
    )
    public suspend fun anchorIndex(
        account: String,
        timeline: String,
    ): Int
}
