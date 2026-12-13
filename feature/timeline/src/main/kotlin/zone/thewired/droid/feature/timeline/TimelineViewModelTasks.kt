package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.data.timeline.TimelineCache
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind

/** The status a server answers when the paging snapshot a cursor points into has expired. */
private const val HTTP_GONE = 410

/** Whether this outcome says the server's paging snapshot expired, so the list must load from the top again. */
internal fun Outcome<*>.isSnapshotExpired(): Boolean =
    this is Outcome.Failure && (error as? SessionError.Server)?.status == HTTP_GONE

/**
 * Learns from the account's [session] whether its server keeps listens and which discovery timeline it offers,
 * given the reader's [consent] to Connected as far as it is known. A saved discovery timeline that is not offered
 * gives way to home. The steps are noted through [debug].
 */
internal suspend fun MutableStateFlow<TimelineUiState>.loadAbilities(
    session: Deferred<AccountSession?>,
    consent: ConnectedConsent?,
    debug: (String) -> Unit,
) {
    val capabilities = session.await()?.capabilities
    val isScrobbleAvailable = capabilities?.has(Capability.Scrobbles) == true
    val discovery = capabilities?.discoveryKind(consent)
    val shown = value.kind
    val isOffered = !shown.isDiscovery() || shown == discovery
    update { state ->
        state.copy(
            isScrobbleAvailable = isScrobbleAvailable,
            discovery = discovery,
            kind = if (isOffered) state.kind else TimelineKind.Home,
        )
    }
    debug("scrobbles available: $isScrobbleAvailable")
    debug("discovery timeline: ${discovery ?: "none"}")
    if (!isOffered) debug("$shown not offered here, showing Home")
}

/**
 * Loads the reader's lists from [session] into this state for the switcher; a failure leaves the switcher
 * without lists. The steps are noted through [debug].
 */
internal suspend fun MutableStateFlow<TimelineUiState>.loadLists(
    session: Deferred<AccountSession?>,
    debug: (String) -> Unit,
) {
    debug("lists requested")
    when (val outcome = session.await()?.run { lists.lists() }) {
        is Outcome.Success -> {
            debug("lists arrived: ${outcome.value.size}")
            update { it.copy(lists = outcome.value) }
        }

        is Outcome.Failure -> {
            debug("lists failed: ${outcome.error}")
        }

        null -> {
            debug("lists skipped: no session")
        }
    }
}

/**
 * Forgets in the saved timelines of [account] each post that appears in [deleted], once, for as long as it is
 * collected. The steps are noted through [debug].
 */
internal suspend fun TimelineCache.forgetDeleted(
    account: AccountKey,
    deleted: Flow<Set<String>>,
    debug: (String) -> Unit,
) {
    var forgotten = emptySet<String>()
    deleted.collect { current ->
        (current - forgotten).forEach { postId ->
            debug("forgetting a deleted post in the saved timelines ($postId)")
            forget(account = account, postKey = postId)
        }
        forgotten = current
    }
}
