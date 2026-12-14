package zone.thewired.droid

import kotlinx.coroutines.CoroutineScope
import zone.thewired.droid.TestDoubles.FakeAccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.ranking.DeviceTrainer
import zone.thewired.droid.core.data.ranking.PersonalModelStore
import zone.thewired.droid.core.database.learning.DeviceImpressionDao
import zone.thewired.droid.core.database.learning.DeviceImpressionEntity
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.ranking.PersonalModel
import kotlin.time.Clock

/** Fakes of what the on-device ranking trainer reads and writes. */
internal object TrainerTestDoubles {
    /** A [DeviceTrainer] with no accounts, training in [scope] over [impressions]. */
    fun trainer(
        scope: CoroutineScope,
        log: LogSink,
        impressions: DeviceImpressionDao = CountingImpressions(),
    ): DeviceTrainer =
        DeviceTrainer(
            accounts = FakeAccountRepository(),
            connected = ConnectedPreferencesRepository(SessionProvider { null }, log),
            impressions = impressions,
            models = NoModels(),
            clock = Clock.System,
            scope = scope,
            log = log,
        )

    /** No stored impressions; counts the training runs by the pruning each one starts with. */
    class CountingImpressions : DeviceImpressionDao {
        /** How many times old impressions were pruned. */
        var prunes: Int = 0

        override suspend fun insertServed(rows: List<DeviceImpressionEntity>) = Unit

        override suspend fun addDwell(
            account: String,
            postId: String,
            millis: Long,
        ): Int = 0

        override suspend fun markEngaged(
            account: String,
            postId: String,
        ): Int = 0

        override suspend fun rowsSince(
            account: String,
            sinceMillis: Long,
        ): List<DeviceImpressionEntity> = emptyList()

        override suspend fun pruneBefore(beforeMillis: Long): Int {
            prunes++
            return 0
        }

        override suspend fun deleteAccount(account: String): Int = 0
    }

    /** A model store that keeps nothing. */
    class NoModels : PersonalModelStore {
        override suspend fun model(account: AccountKey): PersonalModel? = null

        override suspend fun save(
            account: AccountKey,
            model: PersonalModel,
        ) = Unit

        override suspend fun isShared(account: AccountKey): Boolean = false

        override suspend fun setShared(
            account: AccountKey,
            isShared: Boolean,
        ) = Unit
    }
}
