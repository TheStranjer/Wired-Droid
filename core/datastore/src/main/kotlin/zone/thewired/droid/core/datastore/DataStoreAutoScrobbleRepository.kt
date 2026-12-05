package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.nowplaying.PlayerMode

/** An [AutoScrobbleRepository] that keeps the settings in [dataStore]. */
internal class DataStoreAutoScrobbleRepository(
    /** Where the settings are written. */
    private val dataStore: DataStore<Preferences>,
) : AutoScrobbleRepository {
    override val settings: Flow<AutoScrobbleSettings> =
        dataStore.data.map { preferences -> preferences.toAutoScrobbleSettings() }

    override suspend fun update(transform: (AutoScrobbleSettings) -> AutoScrobbleSettings) {
        dataStore.edit { preferences ->
            val updated = transform(preferences.toAutoScrobbleSettings())
            preferences.write(updated)
        }
    }

    /** These preferences as settings, with the default for every missing or unknown value. */
    private fun Preferences.toAutoScrobbleSettings(): AutoScrobbleSettings {
        val defaults = AutoScrobbleSettings()
        return AutoScrobbleSettings(
            optIn = enumNamed<AutoScrobbleOptIn>(this[OPT_IN]) ?: defaults.optIn,
            playerModes = readPlayerModes(),
            accountPlayers = readAccountPlayers(),
            accountNamedPlayers = readAccountNamedPlayers(),
            seenPlayers = this[SEEN_PLAYERS] ?: defaults.seenPlayers,
            isPriorityBypassed = this[PRIORITY_BYPASSED] ?: defaults.isPriorityBypassed,
            priorityOrder = readPriorityOrder(),
            visibility = enumNamed<Visibility>(this[VISIBILITY]) ?: defaults.visibility,
            isKeptListening = this[KEEP_LISTENING] ?: defaults.isKeptListening,
        )
    }

    /** The entry of [E] called [name], or null when there is none. */
    private inline fun <reified E : Enum<E>> enumNamed(name: String?): E? =
        enumValues<E>().firstOrNull { it.name == name }

    /** What follows [prefix] in the name of every key that starts with it. */
    private fun Preferences.suffixesOf(prefix: String): Sequence<String> =
        asMap()
            .keys
            .asSequence()
            .filter { key -> key.name.startsWith(prefix) }
            .map { key -> key.name.removePrefix(prefix) }

    /** The stored mode per package, leaving out modes this version does not know. */
    private fun Preferences.readPlayerModes(): Map<String, PlayerMode> =
        suffixesOf(MODE_PREFIX)
            .mapNotNull { packageName -> modeOf(packageName)?.let { mode -> packageName to mode } }
            .toMap()

    /** The stored mode of [packageName], or null when this version does not know it. */
    private fun Preferences.modeOf(packageName: String): PlayerMode? =
        enumNamed<PlayerMode>(this[stringPreferencesKey(MODE_PREFIX + packageName)])

    /** The stored packages per account `storageKey`. */
    private fun Preferences.readAccountPlayers(): Map<String, Set<String>> =
        suffixesOf(PLAYERS_PREFIX).associateWith { account ->
            this[stringSetPreferencesKey(PLAYERS_PREFIX + account)].orEmpty()
        }

    /** The stored packages whose app name is sent, per account `storageKey`. */
    private fun Preferences.readAccountNamedPlayers(): Map<String, Set<String>> =
        suffixesOf(NAMES_PREFIX).associateWith { account ->
            this[stringSetPreferencesKey(NAMES_PREFIX + account)].orEmpty()
        }

    /** The stored priority order; empty when absent or blank. */
    private fun Preferences.readPriorityOrder(): List<String> =
        this[PRIORITY_ORDER]
            ?.takeUnless { stored -> stored.isBlank() }
            ?.split(ORDER_SEPARATOR)
            .orEmpty()

    /** Replaces everything stored with [settings]. */
    private fun MutablePreferences.write(settings: AutoScrobbleSettings) {
        // The per-app and per-account keys go first, or the ones [settings] no longer holds would survive.
        asMap()
            .keys
            .filter { key -> REWRITTEN_PREFIXES.any { prefix -> key.name.startsWith(prefix) } }
            .forEach { key -> remove(key) }
        settings.playerModes.forEach { (packageName, mode) ->
            this[stringPreferencesKey(MODE_PREFIX + packageName)] = mode.name
        }
        settings.accountPlayers.forEach { (account, packages) ->
            this[stringSetPreferencesKey(PLAYERS_PREFIX + account)] = packages
        }
        settings.accountNamedPlayers.forEach { (account, packages) ->
            this[stringSetPreferencesKey(NAMES_PREFIX + account)] = packages
        }
        this[OPT_IN] = settings.optIn.name
        this[SEEN_PLAYERS] = settings.seenPlayers
        this[PRIORITY_BYPASSED] = settings.isPriorityBypassed
        this[VISIBILITY] = settings.visibility.name
        this[KEEP_LISTENING] = settings.isKeptListening
        writePriorityOrder(settings.priorityOrder)
    }

    /** Stores [order], removing its key when it is empty. */
    private fun MutablePreferences.writePriorityOrder(order: List<String>) {
        if (order.isEmpty()) {
            remove(PRIORITY_ORDER)
        } else {
            this[PRIORITY_ORDER] = order.joinToString(separator = ORDER_SEPARATOR)
        }
    }

    private companion object {
        /** The key of [AutoScrobbleSettings.optIn]. */
        val OPT_IN = stringPreferencesKey("opt_in")

        /** The key of [AutoScrobbleSettings.seenPlayers]. */
        val SEEN_PLAYERS = stringSetPreferencesKey("seen_players")

        /** The key of [AutoScrobbleSettings.isPriorityBypassed]. */
        val PRIORITY_BYPASSED = booleanPreferencesKey("priority_bypassed")

        /** The key of [AutoScrobbleSettings.priorityOrder]. */
        val PRIORITY_ORDER = stringPreferencesKey("priority_order")

        /** The key of [AutoScrobbleSettings.visibility]. */
        val VISIBILITY = stringPreferencesKey("visibility")

        /** The key of [AutoScrobbleSettings.isKeptListening]. */
        val KEEP_LISTENING = booleanPreferencesKey("keep_listening")

        /** Starts the name of each [AutoScrobbleSettings.playerModes] key; the package follows. */
        const val MODE_PREFIX = "mode:"

        /** Starts the name of each [AutoScrobbleSettings.accountPlayers] key; the account's `storageKey` follows. */
        const val PLAYERS_PREFIX = "players:"

        /** Starts the name of each [AutoScrobbleSettings.accountNamedPlayers] key; the `storageKey` follows. */
        const val NAMES_PREFIX = "names:"

        /** The prefixes of the keys that each write removes before storing the current ones. */
        val REWRITTEN_PREFIXES = listOf(MODE_PREFIX, PLAYERS_PREFIX, NAMES_PREFIX)

        /** What separates the packages of [AutoScrobbleSettings.priorityOrder]; no package name holds it. */
        const val ORDER_SEPARATOR = "\n"
    }
}
