package zone.thewired.droid.core.data.ranking

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SettingsStoreApi
import zone.thewired.droid.core.ranking.FeatureSchema
import zone.thewired.droid.core.ranking.PersonalModel
import javax.inject.Inject
import javax.inject.Singleton

/** The name this class writes its log lines under. */
private const val LOG_TAG = "ModelSharing"

/** The settings document the model travels in; its own, so no other document is touched. */
private const val RANKING_APP = "wired-droid-ranking"

/** The key of the model in that document. */
private const val MODEL_KEY = "device_model"

/** The change that removes the model from the server. */
private const val DELETE_MODEL = """{"device_model":null}"""

/**
 * Carries an account's personal ranking model to the reader's other devices through the server's settings store,
 * only for accounts whose reader turned sharing on. The model says what the reader likes, so nothing leaves the
 * phone otherwise, and the weights are never logged.
 */
@Singleton
public class ModelSharing
    @Inject
    constructor(
        /** Opens the session of an account. */
        private val sessions: SessionProvider,
        /** The models and the sharing choices kept on the phone. */
        @param:LocalModels private val models: PersonalModelStore,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** Keeps a publish that is under way from landing after sharing was turned off. */
        private val writes = Mutex()

        /** Whether the reader of [account] shares the model. */
        public suspend fun isShared(account: AccountKey): Boolean = models.isShared(account)

        /** Writes [model] to the server of [account], when its reader shares it and the server can keep it. */
        public suspend fun publish(
            account: AccountKey,
            model: PersonalModel,
        ) {
            writes.withLock {
                if (!models.isShared(account)) return
                val store = settingsStoreOf(account) ?: return
                val document = buildJsonObject { put(key = MODEL_KEY, element = Json.encodeToJsonElement(model)) }
                debug("model publish requested")
                val outcome = store.write(app = RANKING_APP, json = document.toString())
                note(step = "model publish", outcome = outcome)
            }
        }

        /**
         * Takes the server's model for [account] in place of the phone's, when its reader shares it, this app can
         * score with it, and it is newer and trained on more impressions, or the phone has none.
         */
        public suspend fun adopt(account: AccountKey) {
            if (!models.isShared(account)) return
            val store = settingsStoreOf(account) ?: return
            debug("shared model requested")
            when (val answer = store.read(RANKING_APP)) {
                is Outcome.Success -> take(account = account, document = answer.value)
                is Outcome.Failure -> debug("shared model read failed: ${answer.error}")
            }
        }

        /**
         * Keeps whether [account] shares its model; turning it on publishes the phone's model, turning it off
         * deletes the server's copy. The flag is kept even when the server refuses, which the answer says. It runs
         * to the end even when the caller goes away, so leaving the screen does not leave the copy behind.
         */
        public suspend fun setShared(
            account: AccountKey,
            isShared: Boolean,
        ): Outcome<Unit> =
            withContext(NonCancellable) {
                debug("model sharing set: $isShared")
                if (isShared) share(account) else unshare(account)
            }

        /** Turns sharing on for [account] and publishes the phone's model, if it has one. */
        private suspend fun share(account: AccountKey): Outcome<Unit> {
            models.setShared(account = account, isShared = true)
            val model = models.model(account)
            if (model != null) publish(account = account, model = model)
            // A failed publish is only logged: the next training publishes again.
            return Outcome.Success(Unit)
        }

        /** Turns sharing off for [account] and deletes the server's copy of the model. */
        private suspend fun unshare(account: AccountKey): Outcome<Unit> =
            writes.withLock {
                models.setShared(account = account, isShared = false)
                val outcome = settingsStoreOf(account)?.write(app = RANKING_APP, json = DELETE_MODEL)
                if (outcome != null) note(step = "model delete", outcome = outcome)
                outcome ?: Outcome.Success(Unit)
            }

        /** The settings store of [account]'s server, or null when there is no session or the server has none. */
        private suspend fun settingsStoreOf(account: AccountKey): SettingsStoreApi? {
            val session = sessions.session(account)
            val store = session?.takeIf { it.capabilities.has(Capability.SettingsStore) }?.settingsStore
            if (store == null) debug("model sharing skipped: no settings store")
            return store
        }

        /** Keeps the model [document] holds for [account] when it beats the phone's. */
        private suspend fun take(
            account: AccountKey,
            document: String?,
        ) {
            val remote = document?.let { modelIn(it) }
            if (remote == null) {
                debug("no readable shared model")
                return
            }
            val local = models.model(account)
            if (remote.isAdoptedOver(local)) {
                models.save(account = account, model = remote)
                debug("shared model adopted: rows ${remote.rows}")
            } else {
                debug("shared model left: rows ${remote.rows}, schema ${remote.schema}")
            }
        }

        /** Logs how the server answered the [step] that gave [outcome]. */
        private fun note(
            step: String,
            outcome: Outcome<Unit>,
        ) {
            when (outcome) {
                is Outcome.Success -> debug("$step done")
                is Outcome.Failure -> debug("$step failed: ${outcome.error}")
            }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

/** The model the settings [document] holds, or null when it is missing or broken. */
internal fun modelIn(document: String): PersonalModel? =
    try {
        val settings = Json.parseToJsonElement(document) as? JsonObject
        settings?.get(MODEL_KEY)?.let { Json.decodeFromJsonElement<PersonalModel>(it) }
    } catch (ignored: IllegalArgumentException) {
        // A SerializationException is an IllegalArgumentException. Its message quotes the document, which
        // holds the weights, so it is not logged.
        null
    }

/** Whether this model, from the server, is one to keep in place of [local]. */
internal fun PersonalModel.isAdoptedOver(local: PersonalModel?): Boolean {
    val isScorable = schema == FeatureSchema.VERSION && weights.size == FeatureSchema.NAMES.size + 1
    val isNewer = local == null || trainedAtMillis > local.trainedAtMillis
    val isLarger = local == null || rows > local.rows
    return isScorable && isNewer && isLarger
}
