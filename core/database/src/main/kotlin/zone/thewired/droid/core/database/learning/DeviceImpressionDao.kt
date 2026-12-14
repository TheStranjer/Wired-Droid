package zone.thewired.droid.core.database.learning

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/** Reads and writes the impressions the on-device ranking model learns from. */
@Dao
public interface DeviceImpressionDao {
    /** Stores the served [rows]; one already stored for the same account, post and time is kept as it is. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    public suspend fun insertServed(rows: List<DeviceImpressionEntity>)

    /**
     * Adds [millis] of dwell time to the latest serving of the post [postId] to [account]; returns how many rows
     * changed, 0 when the post was never served.
     */
    @Query(
        "UPDATE device_impressions SET dwellMillis = dwellMillis + :millis " +
            "WHERE account = :account AND postId = :postId AND servedAtMillis = " +
            "(SELECT MAX(servedAtMillis) FROM device_impressions WHERE account = :account AND postId = :postId)",
    )
    public suspend fun addDwell(
        account: String,
        postId: String,
        millis: Long,
    ): Int

    /**
     * Marks the latest serving of the post [postId] to [account] as engaged with; returns how many rows changed,
     * 0 when the post was never served.
     */
    @Query(
        "UPDATE device_impressions SET isEngaged = 1 " +
            "WHERE account = :account AND postId = :postId AND servedAtMillis = " +
            "(SELECT MAX(servedAtMillis) FROM device_impressions WHERE account = :account AND postId = :postId)",
    )
    public suspend fun markEngaged(
        account: String,
        postId: String,
    ): Int

    /** The impressions of [account] served at [sinceMillis] or later, oldest first. */
    @Query(
        "SELECT * FROM device_impressions WHERE account = :account AND servedAtMillis >= :sinceMillis " +
            "ORDER BY servedAtMillis",
    )
    public suspend fun rowsSince(
        account: String,
        sinceMillis: Long,
    ): List<DeviceImpressionEntity>

    /** Forgets every impression served before [beforeMillis]; returns how many. */
    @Query("DELETE FROM device_impressions WHERE servedAtMillis < :beforeMillis")
    public suspend fun pruneBefore(beforeMillis: Long): Int

    /** Forgets every impression of [account]; returns how many. */
    @Query("DELETE FROM device_impressions WHERE account = :account")
    public suspend fun deleteAccount(account: String): Int
}
