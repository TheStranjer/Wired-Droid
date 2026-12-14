package zone.thewired.droid.core.database.learning

import androidx.room.Entity

/**
 * One candidate served to the reader for on-device ranking, and what the reader did with it. Never leaves the phone.
 */
@Entity(tableName = "device_impressions", primaryKeys = ["account", "postId", "servedAtMillis"])
public data class DeviceImpressionEntity(
    /** The `storageKey` of the account. */
    val account: String,
    /** The post's id on the account's server. */
    val postId: String,
    /** When it was served, in milliseconds since the epoch. */
    val servedAtMillis: Long,
    /** The ranking features as a JSON array of numbers, schema [schema]. */
    val features: String,
    /** The feature schema. */
    val schema: Int,
    /** The server's score. */
    val serverScore: Double,
    /** Whether the server picked it to explore. */
    val isExploration: Boolean,
    /** How long it stayed at least half in view, in milliseconds. */
    val dwellMillis: Long = 0,
    /** Whether the reader liked, boosted or replied to it. */
    val isEngaged: Boolean = false,
)
