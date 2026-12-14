package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedPreferencesChange
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind

/** The choices the consent question offers, in order. */
internal val OFFERED_CONSENTS: List<ConnectedConsent> =
    listOf(ConnectedConsent.Off, ConnectedConsent.Connected, ConnectedConsent.Learning, ConnectedConsent.Device)

/**
 * Asks the reader of [account] how far to opt in to Connected, through [state], and keeps the timeline to what
 * they chose: off hides Connected. The preferences come from [repository]; work runs in [scope].
 */
internal class ConnectedConsentAsker(
    /** The account asked, or null when its key did not parse. */
    private val account: AccountKey?,
    /** Every account's Connected preferences. */
    private val repository: ConnectedPreferencesRepository,
    /** The timeline's state, whose preferences, discovery timeline and shown kind this class keeps. */
    private val state: MutableStateFlow<TimelineUiState>,
    /** The account's session, or null when it is gone. */
    private val session: Deferred<AccountSession?>,
    /** Where the work runs; the view model's scope. */
    private val scope: CoroutineScope,
    /** Writes one step to the log. */
    private val debug: (String) -> Unit,
    /** Runs with the reason a choice could not be saved. */
    private val onError: (SessionError) -> Unit,
) {
    /** Reads the preferences once the server turns out to have Connected, and follows what is known of them. */
    fun start() {
        val key = account ?: return
        scope.launch {
            state
                .map { it.discovery }
                .distinctUntilChanged()
                .filter { it == TimelineKind.Connected }
                .take(1)
                // The answer arrives through the preferences below, and the repository logs a failure.
                .collect { val _ = repository.refresh(key) }
        }
        scope.launch { repository.preferences(key).filterNotNull().collect { apply(it) } }
        scope.launch {
            repository.isPostponed(key).collect { isPostponed ->
                state.update { it.copy(isConsentPostponed = isPostponed) }
            }
        }
    }

    /** Saves [consent] as the reader's choice. */
    fun choose(consent: ConnectedConsent) {
        val key = account ?: return
        debug("consent chosen: $consent")
        scope.launch {
            val outcome = repository.save(account = key, change = ConnectedPreferencesChange(consent = consent))
            if (outcome is Outcome.Failure) {
                debug("saving the consent failed: ${outcome.error}")
                onError(outcome.error)
            }
        }
    }

    /** Puts the question off until the app restarts. */
    fun postpone() {
        val key = account ?: return
        repository.postpone(key)
    }

    /** Takes [preferences] into the state; a discovery timeline no longer offered gives way to home. */
    private suspend fun apply(preferences: ConnectedPreferences) {
        val discovery = session.await()?.run { capabilities.discoveryKind(preferences.consent) }
        state.update { shown ->
            val isGone = shown.kind.isDiscovery() && shown.kind != discovery
            shown.copy(
                connectedPreferences = preferences,
                discovery = discovery,
                kind = if (isGone) TimelineKind.Home else shown.kind,
            )
        }
        debug("consent known: ${preferences.consent ?: "unchosen"}, discovery ${discovery ?: "none"}")
    }
}
