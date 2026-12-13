package zone.thewired.droid.core.data.timeline

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SettingsStoreApi

/** The settings document the choice is kept in; shared with the web client, so not the app's own document. */
private const val WIRED_APP = "wired"

/** The name of the choice, in the settings document and in the phone's keys. */
private const val CHOICE_KEY = "default_timeline"

/** The tag of the breadcrumbs. */
private const val LOG_TAG = "default-timeline"

/** [DefaultTimelines] kept in [dataStore] and, where the server has a settings store, in its `wired` document. */
internal class DataStoreDefaultTimelines(
    /** Where the choices are kept on the phone. */
    private val dataStore: DataStore<Preferences>,
    /** Opens the session of an account. */
    private val sessions: SessionProvider,
    /** Where breadcrumbs go. */
    private val log: LogSink,
) : DefaultTimelines {
    override fun observe(account: AccountKey): Flow<DefaultTimeline> =
        dataStore.data
            .map { DefaultTimeline.fromWire(it[keyOf(account)]) ?: DefaultTimeline.Home }
            .distinctUntilChanged()

    override suspend fun sync(account: AccountKey) {
        note("default timeline sync requested")
        val store = settingsStoreOf(account) ?: return
        when (val answer = store.read(WIRED_APP)) {
            is Outcome.Success -> adopt(account = account, document = answer.value)
            is Outcome.Failure -> note("default timeline read failed: ${answer.error}")
        }
    }

    override suspend fun set(
        account: AccountKey,
        choice: DefaultTimeline,
    ) {
        keep(account = account, choice = choice)
        note("default timeline chosen: ${choice.wireName}")
        val store = settingsStoreOf(account) ?: return
        // A write merges into the document, so only this key is sent and the other keys stay.
        val change = buildJsonObject { put(key = CHOICE_KEY, value = choice.wireName) }
        when (val answer = store.write(app = WIRED_APP, json = change.toString())) {
            is Outcome.Success -> note("default timeline written to server: ${choice.wireName}")
            is Outcome.Failure -> note("default timeline write failed: ${answer.error}")
        }
    }

    /** The key [account]'s choice is kept under on the phone. */
    private fun keyOf(account: AccountKey): Preferences.Key<String> =
        stringPreferencesKey("$CHOICE_KEY ${account.storageKey}")

    /** The settings store of [account]'s server, or null when there is no session or the server has none. */
    private suspend fun settingsStoreOf(account: AccountKey): SettingsStoreApi? {
        val session = sessions.session(account)
        val store = session?.takeIf { it.capabilities.has(Capability.SettingsStore) }?.settingsStore
        if (store == null) note(if (session == null) "no session" else "no settings store")
        return store
    }

    /** Keeps the choice [document] names for [account]; a document naming none leaves the phone's choice. */
    private suspend fun adopt(
        account: AccountKey,
        document: String?,
    ) {
        val choice = choiceIn(document)
        if (choice == null) {
            note("no default timeline on server")
            return
        }
        keep(account = account, choice = choice)
        note("default timeline from server: ${choice.wireName}")
    }

    /** The choice the settings [document] names, or null when it is missing, broken or names none. */
    private fun choiceIn(document: String?): DefaultTimeline? {
        val settings = document?.let { parseJson(it) } as? JsonObject
        val word = settings?.get(CHOICE_KEY) as? JsonPrimitive
        return DefaultTimeline.fromWire(word?.contentOrNull)
    }

    /** [text] as JSON, or null when it is not JSON. */
    private fun parseJson(text: String) =
        try {
            Json.parseToJsonElement(text)
        } catch (expected: SerializationException) {
            // A broken document counts as none.
            note("settings document unreadable")
            null
        }

    /** Keeps [choice] for [account] on the phone. */
    private suspend fun keep(
        account: AccountKey,
        choice: DefaultTimeline,
    ) {
        val _ = dataStore.edit { it[keyOf(account)] = choice.wireName }
    }

    /** Writes one step to the log. */
    private fun note(message: String) {
        log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
    }
}
