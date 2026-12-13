package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.timeline.DefaultTimeline
import zone.thewired.droid.core.data.timeline.DefaultTimelines
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.TimelineKind

/**
 * Opens the timeline of [account] on the one chosen as its default, through [state], where its server still offers
 * it. The choice comes from [defaults], which is then asked to read it from the server for next time; work runs in
 * [scope].
 */
internal class DefaultTimelineOpener(
    /** The account whose timeline this is, or null when its key did not parse. */
    private val account: AccountKey?,
    /** Which timeline each account opens on. */
    private val defaults: DefaultTimelines,
    /** Every account's Connected preferences, which say whether the reader turned Connected off. */
    private val connected: ConnectedPreferencesRepository,
    /** The timeline's state, whose shown kind this class sets. */
    private val state: MutableStateFlow<TimelineUiState>,
    /** The account's session, or null when it is gone. */
    private val session: Deferred<AccountSession?>,
    /** Where the work runs; the view model's scope. */
    private val scope: CoroutineScope,
    /** Writes one step to the log. */
    private val debug: (String) -> Unit,
) {
    /** Shows the default timeline, then reads the choice again from the server. */
    fun open() {
        val key = account ?: return
        scope.launch {
            show(key)
            defaults.sync(key)
        }
    }

    /** Shows the timeline chosen for the account [key], unless the reader has left home meanwhile. */
    private suspend fun show(key: AccountKey) {
        val choice = defaults.observe(key).first()
        debug("default timeline: $choice")
        val capabilities = session.await()?.capabilities
        val consent = connected.cached(key)?.consent
        val isOffered = isAvailable(choice = choice, capabilities = capabilities, consent = consent)
        if (!isOffered) debug("default $choice not offered, staying on Home")
        val target = if (isOffered) choice.kind else TimelineKind.Home
        state.update { if (it.kind == TimelineKind.Home) it.copy(kind = target, newCount = 0) else it }
    }

    /** Whether a server with [capabilities] offers [choice] to a reader with [consent] to Connected. */
    private fun isAvailable(
        choice: DefaultTimeline,
        capabilities: Capabilities?,
        consent: ConnectedConsent?,
    ): Boolean =
        when (choice) {
            DefaultTimeline.Home, DefaultTimeline.Local, DefaultTimeline.Federated -> true
            DefaultTimeline.Connected, DefaultTimeline.Trending -> capabilities?.discoveryKind(consent) == choice.kind
        }
}
