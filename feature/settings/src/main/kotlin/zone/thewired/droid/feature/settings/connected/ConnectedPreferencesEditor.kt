package zone.thewired.droid.feature.settings.connected

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.ranking.ModelSharing
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferencesChange
import zone.thewired.droid.core.protocol.session.Outcome

/**
 * Reads and changes the Connected preferences of [account], keeping [state] to what the server has. The
 * preferences come from [repository], whether the on-device model is shared from [sharing]; work runs in [scope].
 */
internal class ConnectedPreferencesEditor(
    /** The account edited, or null when its key did not parse. */
    private val account: AccountKey?,
    /** Every account's Connected preferences. */
    private val repository: ConnectedPreferencesRepository,
    /** Tells and changes whether the on-device ranking model travels to other devices. */
    private val sharing: ModelSharing,
    /** The screen's state, whose preferences and error this class keeps. */
    private val state: MutableStateFlow<ConnectedWeightsUiState>,
    /** Where the work runs; the view model's scope. */
    private val scope: CoroutineScope,
    /** Writes one step to the log. */
    private val debug: (String) -> Unit,
) {
    /** Reads the preferences from the server and follows what is known of them. */
    fun start() {
        val key = account ?: return
        scope.launch {
            val outcome = repository.refresh(key)
            // Only logged: the weights' own load already reports a server without Connected.
            if (outcome is Outcome.Failure) debug("preferences refresh failed: ${outcome.error}")
        }
        scope.launch {
            repository.preferences(key).collect { preferences ->
                state.update { it.copy(preferences = preferences) }
            }
        }
        scope.launch {
            val isShared = sharing.isShared(key)
            state.update { it.copy(isModelShared = isShared) }
        }
    }

    /** Shows and keeps whether the on-device model [isShared], showing why when the server's copy stays. */
    fun setModelShared(isShared: Boolean) {
        val key = account ?: return
        debug("model sharing switched: $isShared")
        state.update { it.copy(isModelShared = isShared) }
        scope.launch {
            val outcome = sharing.setShared(account = key, isShared = isShared)
            if (outcome is Outcome.Failure) state.update { it.copy(error = outcome.error) }
        }
    }

    /** Saves [consent] as how far the reader opts in. */
    fun setConsent(consent: ConnectedConsent) {
        val key = account ?: return
        debug("consent chosen: $consent")
        save(key = key, change = ConnectedPreferencesChange(consent = consent))
    }

    /** Saves whether the language filter is [isOn]. */
    fun setLanguageFilter(isOn: Boolean) {
        val key = account ?: return
        debug("language filter switched: $isOn")
        save(key = key, change = ConnectedPreferencesChange(isLanguageFilterOn = isOn))
    }

    /** Saves [codes] as the languages the filter keeps, no more than [MAX_LANGUAGES] of them. */
    fun setLanguages(codes: List<String>) {
        val key = account ?: return
        debug("languages chosen: $codes")
        save(key = key, change = ConnectedPreferencesChange(languages = codes.take(MAX_LANGUAGES)))
    }

    /** Saves [change] for the account of [key], showing why when the server refuses it. */
    private fun save(
        key: AccountKey,
        change: ConnectedPreferencesChange,
    ) {
        scope.launch {
            val outcome = repository.save(account = key, change = change)
            if (outcome is Outcome.Failure) {
                debug("preferences save failed: ${outcome.error}")
                state.update { it.copy(error = outcome.error) }
            }
        }
    }
}
