package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** An [AppSettingsRepository] that keeps the settings in [dataStore]. */
public class DataStoreAppSettingsRepository(
    /** Where the settings are written. */
    private val dataStore: DataStore<Preferences>,
) : AppSettingsRepository {
    override val settings: Flow<AppSettings> = dataStore.data.map { preferences -> preferences.toSettings() }

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { preferences ->
            val updated = transform(preferences.toSettings())
            preferences[THEME_ID] = updated.themeId
            preferences[AVATARS_SHOWN] = updated.areAvatarsShown
            preferences[MEDIA_SHOWN] = updated.isMediaShown
            preferences[PUSH_ENABLED] = updated.isPushEnabled
            preferences[LISTENS_SHOWN] = updated.areListensShown
            preferences[LISTEN_MAX_AGE_AMOUNT] = updated.listenMaxAgeAmount
            preferences[LISTEN_MAX_AGE_UNIT] = updated.listenMaxAgeUnit.name
            preferences[LISTEN_SOURCE_SHOWN] = updated.isListenSourceShown
            val account = updated.activeAccount
            if (account == null) {
                preferences.remove(ACTIVE_ACCOUNT)
            } else {
                preferences[ACTIVE_ACCOUNT] = account
            }
        }
    }

    /** These preferences as settings, with the default for every missing key. */
    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            themeId = this[THEME_ID] ?: defaults.themeId,
            areAvatarsShown = this[AVATARS_SHOWN] ?: defaults.areAvatarsShown,
            isMediaShown = this[MEDIA_SHOWN] ?: defaults.isMediaShown,
            activeAccount = this[ACTIVE_ACCOUNT],
            isPushEnabled = this[PUSH_ENABLED] ?: defaults.isPushEnabled,
            areListensShown = this[LISTENS_SHOWN] ?: defaults.areListensShown,
            listenMaxAgeAmount = this[LISTEN_MAX_AGE_AMOUNT] ?: defaults.listenMaxAgeAmount,
            listenMaxAgeUnit =
                this[LISTEN_MAX_AGE_UNIT]?.let { stored -> ListenAgeUnit.entries.firstOrNull { it.name == stored } }
                    ?: defaults.listenMaxAgeUnit,
            isListenSourceShown = this[LISTEN_SOURCE_SHOWN] ?: defaults.isListenSourceShown,
        )
    }

    private companion object {
        /** The key of [AppSettings.themeId]. */
        val THEME_ID = stringPreferencesKey("theme_id")

        /** The key of [AppSettings.areAvatarsShown]. */
        val AVATARS_SHOWN = booleanPreferencesKey("avatars_shown")

        /** The key of [AppSettings.isMediaShown]. */
        val MEDIA_SHOWN = booleanPreferencesKey("media_shown")

        /** The key of [AppSettings.activeAccount]. */
        val ACTIVE_ACCOUNT = stringPreferencesKey("active_account")

        /** The key of [AppSettings.isPushEnabled]. */
        val PUSH_ENABLED = booleanPreferencesKey("push_enabled")

        /** The key of [AppSettings.areListensShown]. */
        val LISTENS_SHOWN = booleanPreferencesKey("listens_shown")

        /** The key of [AppSettings.listenMaxAgeAmount]. */
        val LISTEN_MAX_AGE_AMOUNT = intPreferencesKey("listen_max_age_amount")

        /** The key of [AppSettings.listenMaxAgeUnit]. */
        val LISTEN_MAX_AGE_UNIT = stringPreferencesKey("listen_max_age_unit")

        /** The key of [AppSettings.isListenSourceShown]. */
        val LISTEN_SOURCE_SHOWN = booleanPreferencesKey("listen_source_shown")
    }
}
