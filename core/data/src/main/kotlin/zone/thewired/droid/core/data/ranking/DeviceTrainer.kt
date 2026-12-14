package zone.thewired.droid.core.data.ranking

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.database.learning.DeviceImpressionDao
import zone.thewired.droid.core.database.learning.DeviceImpressionEntity
import zone.thewired.droid.core.database.learning.decodeFeatures
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.ranking.FeatureSchema
import zone.thewired.droid.core.ranking.PersonalModel
import zone.thewired.droid.core.ranking.TrainingRow
import zone.thewired.droid.core.ranking.train
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The name this class writes its log lines under. */
private const val LOG_TAG = "DeviceTrainer"

/** How long impressions are kept and trained on. */
private val KEPT_FOR = 30.days

/** How old a model may get before it is trained again. */
private val RETRAIN_AFTER = 24.hours

/** How long a look counts as engaging, without a like, boost or reply. */
private const val ENGAGED_DWELL_MILLIS = 5_000L

/**
 * Trains each on-device-ranking account's personal model from its impressions, at most once a day, in [scope].
 * Thread-safe: a run already going makes a new request do nothing.
 */
@Singleton
public class DeviceTrainer
    @Inject
    constructor(
        /** The signed-in accounts. */
        private val accounts: AccountRepository,
        /** Tells which accounts chose ranking on the device. */
        private val connected: ConnectedPreferencesRepository,
        /** The impressions to train on. */
        private val impressions: DeviceImpressionDao,
        /** Keeps the trained models. */
        private val models: PersonalModelStore,
        /** Tells the time. */
        private val clock: Clock,
        /** Where training runs. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** Whether a run is going. */
        private val isRunning = AtomicBoolean(false)

        /** Trains, in the background, every model that is due; does nothing while an earlier request still runs. */
        public fun trainIfDue() {
            if (!isRunning.compareAndSet(false, true)) {
                debug("training already running")
                return
            }
            debug("training requested")
            scope.launch {
                try {
                    runOnce()
                } finally {
                    isRunning.set(false)
                }
            }
        }

        /** Forgets old impressions, then trains every account that is due. */
        private suspend fun runOnce() {
            val now = clock.now()
            val pruned = impressions.pruneBefore((now - KEPT_FOR).toEpochMilliseconds())
            debug("old impressions pruned: $pruned")
            accounts.accounts.first().forEach { trainFor(account = it.key, now = now) }
        }

        /** Trains the model of [account] when it ranks on the device and its model is due at [now]. */
        private suspend fun trainFor(
            account: AccountKey,
            now: Instant,
        ) {
            debug("training account: ${account.server.origin}")
            if (!isRankedOnDevice(account) || isTrainedRecently(account = account, now = now)) return
            retrain(account = account, now = now)
        }

        /** Whether the reader of [account] chose ranking on the device, asking the server when that is not known. */
        private suspend fun isRankedOnDevice(account: AccountKey): Boolean {
            val consent =
                connected.cached(account)?.consent
                    ?: (connected.refresh(account) as? Outcome.Success)?.run { value.consent }
            val isOnDevice = consent == ConnectedConsent.Device
            if (!isOnDevice) debug("training skipped: consent ${consent ?: "unknown"}")
            return isOnDevice
        }

        /** Whether the model of [account] is too new at [now] to be trained again. */
        private suspend fun isTrainedRecently(
            account: AccountKey,
            now: Instant,
        ): Boolean {
            val trainedAtMillis = models.model(account)?.trainedAtMillis ?: return false
            val isRecent = now.toEpochMilliseconds() - trainedAtMillis < RETRAIN_AFTER.inWholeMilliseconds
            if (isRecent) debug("training skipped: trained within a day")
            return isRecent
        }

        /** Trains the model of [account] at [now] and keeps it; the old one stays when there is no new one. */
        private suspend fun retrain(
            account: AccountKey,
            now: Instant,
        ) {
            val rows =
                impressions
                    .rowsSince(account = account.storageKey, sinceMillis = (now - KEPT_FOR).toEpochMilliseconds())
                    .mapNotNull { it.toTrainingRow() }
            val model = train(rows = rows, nowMillis = now.toEpochMilliseconds())
            if (model == null) {
                debug("training skipped: not enough impressions (${rows.size})")
            } else if (!model.isFinite()) {
                debug("training skipped: numbers out of range")
            } else {
                models.save(account = account, model = model)
                debug("model trained: rows ${model.rows}")
            }
        }

        /** This impression as the trainer learns from it, or null when this app cannot read its features. */
        private fun DeviceImpressionEntity.toTrainingRow(): TrainingRow? {
            if (schema != FeatureSchema.VERSION) return null
            val decoded = decodeFeatures(features)?.takeIf { it.size == FeatureSchema.NAMES.size } ?: return null
            return TrainingRow(
                features = decoded,
                serverScore = serverScore,
                isEngaged = isEngaged || dwellMillis >= ENGAGED_DWELL_MILLIS,
            )
        }

        /** Whether every number of this model is finite; the huge ones a server may send overflow in training. */
        private fun PersonalModel.isFinite(): Boolean = (weights + bias).all { it.isFinite() }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
