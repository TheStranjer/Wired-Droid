package zone.thewired.droid.core.data.emoji

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey

/** How many recent emoji an account keeps. */
internal const val RECENT_EMOJI_LIMIT = 32

/** The tag of the breadcrumbs. */
private const val LOG_TAG = "recent-emoji"

/** [RecentEmojis] kept in [dataStore], one JSON list per account. */
internal class DataStoreRecentEmojis(
    /** Where the lists are kept. */
    private val dataStore: DataStore<Preferences>,
    /** Where breadcrumbs go. */
    private val log: LogSink,
) : RecentEmojis {
    override fun observe(account: AccountKey): Flow<List<RecentEmoji>> =
        dataStore.data
            .map { decode(it[keyOf(account)]) }
            .distinctUntilChanged()

    override suspend fun use(
        account: AccountKey,
        emoji: RecentEmoji,
    ) {
        val _ =
            dataStore.edit { prefs ->
                val others = decode(prefs[keyOf(account)]).filterNot { it.emoji == emoji.emoji }
                prefs[keyOf(account)] = Json.encodeToString((listOf(emoji) + others).take(RECENT_EMOJI_LIMIT))
            }
        note("recent emoji used (custom: ${emoji.url != null})")
    }

    /** The key [account]'s list is kept under. */
    private fun keyOf(account: AccountKey): Preferences.Key<String> =
        stringPreferencesKey("recent ${account.storageKey}")

    /** The list stored as [text]; empty when there is none or it cannot be read. */
    private fun decode(text: String?): List<RecentEmoji> {
        if (text == null) return emptyList()
        return try {
            Json.decodeFromString<List<RecentEmoji>>(text)
        } catch (expected: SerializationException) {
            // A broken list counts as none.
            note("recent emoji list unreadable")
            emptyList()
        }
    }

    /** Writes one step to the log. */
    private fun note(message: String) {
        log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
    }
}
