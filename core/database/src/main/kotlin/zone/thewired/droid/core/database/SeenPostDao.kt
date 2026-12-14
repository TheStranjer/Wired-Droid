package zone.thewired.droid.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

/**
 * Reads and writes which posts each account has seen. Nothing was compiled against an earlier shape of this
 * interface, so it needs no `DefaultImpls` compatibility stubs for its transaction.
 */
@Dao
@JvmDefaultWithoutCompatibility
public interface SeenPostDao {
    /**
     * Records that [account] had the post [postId] in view for [dwellMillis] at [nowMillis]. A post already
     * recorded gets the dwell added and keeps when it was first seen.
     */
    @Transaction
    public suspend fun record(
        account: String,
        postId: String,
        nowMillis: Long,
        dwellMillis: Long,
    ) {
        // Not an SQL upsert: the SQLite of the oldest supported Android has none.
        if (addDwell(account = account, postId = postId, dwellMillis = dwellMillis) == 0) {
            insert(
                SeenPostEntity(
                    account = account,
                    postId = postId,
                    firstSeenAtMillis = nowMillis,
                    dwellMillis = dwellMillis,
                ),
            )
        }
    }

    /**
     * Adds [dwellMillis] to the post [postId] seen by [account]; returns how many rows changed, 0 when the post
     * was never recorded.
     */
    @Query(
        "UPDATE seen_posts SET dwellMillis = dwellMillis + :dwellMillis " +
            "WHERE account = :account AND postId = :postId",
    )
    public suspend fun addDwell(
        account: String,
        postId: String,
        dwellMillis: Long,
    ): Int

    /** Stores [row], a post not recorded before. */
    @Insert
    public suspend fun insert(row: SeenPostEntity)

    /** The posts [account] first saw at [sinceMillis] or later, oldest first. */
    @Query(
        "SELECT * FROM seen_posts WHERE account = :account AND firstSeenAtMillis >= :sinceMillis " +
            "ORDER BY firstSeenAtMillis",
    )
    public suspend fun seenSince(
        account: String,
        sinceMillis: Long,
    ): List<SeenPostEntity>

    /** Forgets every post first seen before [beforeMillis]; returns how many. */
    @Query("DELETE FROM seen_posts WHERE firstSeenAtMillis < :beforeMillis")
    public suspend fun pruneBefore(beforeMillis: Long): Int

    /** Forgets every post [account] saw; returns how many. */
    @Query("DELETE FROM seen_posts WHERE account = :account")
    public suspend fun deleteAccount(account: String): Int
}
