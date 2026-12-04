package zone.thewired.droid.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/**
 * Reads and writes the cached timelines. Nothing was compiled against an earlier shape of this interface, so it
 * needs no `DefaultImpls` compatibility stubs for its transactions: nothing would ever call them.
 */
@Dao
@JvmDefaultWithoutCompatibility
public interface TimelineDao {
    /** Up to [limit] cached posts of [timeline] read as [account], newest first, skipping the first [offset]. */
    @Query(
        "SELECT * FROM timeline_posts WHERE account = :account AND timeline = :timeline " +
            "ORDER BY position ASC LIMIT :limit OFFSET :offset",
    )
    public suspend fun posts(
        account: String,
        timeline: String,
        limit: Int,
        offset: Int,
    ): List<TimelinePostEntity>

    /** Stores [posts], replacing any with the same account, timeline and id. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insertPosts(posts: List<TimelinePostEntity>)

    /** Forgets every cached post of [timeline] read as [account]. */
    @Query("DELETE FROM timeline_posts WHERE account = :account AND timeline = :timeline")
    public suspend fun clearPosts(
        account: String,
        timeline: String,
    )

    /** The cursor of [timeline] read as [account], or null when nothing is cached. */
    @Query("SELECT * FROM timeline_cursors WHERE account = :account AND timeline = :timeline")
    public suspend fun cursor(
        account: String,
        timeline: String,
    ): TimelineCursorEntity?

    /** Stores [cursor], replacing the one of the same account and timeline. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun saveCursor(cursor: TimelineCursorEntity)

    /** Forgets the post [postId] in every timeline of [account], as when it was deleted. */
    @Query("DELETE FROM timeline_posts WHERE account = :account AND postId = :postId")
    public suspend fun deletePost(
        account: String,
        postId: String,
    )

    /** Forgets every cached post of [account]. */
    @Query("DELETE FROM timeline_posts WHERE account = :account")
    public suspend fun clearAccountPosts(account: String)

    /** Forgets every cursor of [account]. */
    @Query("DELETE FROM timeline_cursors WHERE account = :account")
    public suspend fun clearAccountCursors(account: String)

    /** Replaces the cached part of the cursor's timeline with [posts], the newest page, and stores [cursor]. */
    @Transaction
    public suspend fun replace(
        posts: List<TimelinePostEntity>,
        cursor: TimelineCursorEntity,
    ) {
        clearPosts(account = cursor.account, timeline = cursor.timeline)
        insertPosts(posts)
        saveCursor(cursor)
    }

    /** Adds [posts], an older page, to the cursor's timeline and stores [cursor]. */
    @Transaction
    public suspend fun append(
        posts: List<TimelinePostEntity>,
        cursor: TimelineCursorEntity,
    ) {
        insertPosts(posts)
        saveCursor(cursor)
    }
}
