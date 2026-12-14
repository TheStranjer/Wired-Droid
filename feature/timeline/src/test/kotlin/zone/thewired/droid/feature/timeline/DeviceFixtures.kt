package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.data.ranking.DeviceConnectedFeed
import zone.thewired.droid.core.data.ranking.PersonalModelStore
import zone.thewired.droid.core.database.learning.DeviceImpressionDao
import zone.thewired.droid.core.database.learning.DeviceImpressionEntity
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.ranking.PersonalModel
import kotlin.time.Clock

/** What the timeline tests need to rank on the phone, without a database. */
internal object DeviceFixtures {
    /** A device-ranked feed that records into [impressions] and ranks with the models of [models]. */
    fun feed(
        log: LogSink,
        impressions: DeviceImpressionDao = MemoryImpressions(),
        models: PersonalModelStore = MemoryModels(),
    ): DeviceConnectedFeed =
        DeviceConnectedFeed(models = models, impressions = impressions, clock = Clock.System, log = log)

    /** Served impressions held in memory, so a test's virtual time never waits on a database thread. */
    class MemoryImpressions : DeviceImpressionDao {
        /** The served rows, in the order they were stored. */
        val rows: MutableList<DeviceImpressionEntity> = mutableListOf()

        /** The dwell and engagement written, in order, e.g. `dwell 1 2000`. */
        val calls: MutableList<String> = mutableListOf()

        override suspend fun insertServed(rows: List<DeviceImpressionEntity>) {
            this.rows += rows
        }

        override suspend fun addDwell(
            account: String,
            postId: String,
            millis: Long,
        ): Int {
            calls += "dwell $postId $millis"
            return 1
        }

        override suspend fun markEngaged(
            account: String,
            postId: String,
        ): Int {
            calls += "engaged $postId"
            return 1
        }

        override suspend fun rowsSince(
            account: String,
            sinceMillis: Long,
        ): List<DeviceImpressionEntity> = rows.filter { it.account == account && it.servedAtMillis >= sinceMillis }

        override suspend fun pruneBefore(beforeMillis: Long): Int = 0

        override suspend fun deleteAccount(account: String): Int = 0
    }

    /** Models held in memory. */
    class MemoryModels : PersonalModelStore {
        /** The model kept for each account. */
        val saved: MutableMap<AccountKey, PersonalModel> = mutableMapOf()

        override suspend fun model(account: AccountKey): PersonalModel? = saved[account]

        override suspend fun save(
            account: AccountKey,
            model: PersonalModel,
        ) {
            saved[account] = model
        }

        override suspend fun isShared(account: AccountKey): Boolean = false

        override suspend fun setShared(
            account: AccountKey,
            isShared: Boolean,
        ) = Unit
    }
}
