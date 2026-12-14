package zone.thewired.droid.feature.timeline

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import zone.thewired.droid.core.data.connected.SEEN_WINDOW
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.TimelineKind

/**
 * The pages of [shown] straight from the server, as [fetch] reads them; those of Connected pass through a
 * [SeenSinkingLoader], which sinks what the reader has seen where their consent asks the phone to.
 */
internal fun TimelineViewModel.serverPages(
    shown: TimelineKind,
    fetch: suspend (Cursor?) -> Outcome<Page<Post>>,
): Flow<PagingData<Post>> {
    val key = accountKey
    if (shown != TimelineKind.Connected || key == null) return sessionPager(load = fetch).flow
    val loader =
        SeenSinkingLoader(
            fetch = fetch,
            consent = { connectedConsent(key) },
            seenLately = { sources.seen.since(account = key, age = SEEN_WINDOW) },
            debug = ::debug,
        )
    return sessionPager(load = loader::load).flow
}

/**
 * How far the reader of the account [key] opts in to Connected, asking the server when the first page arrived before
 * the preferences did; null when the server cannot say.
 */
private suspend fun TimelineViewModel.connectedConsent(key: AccountKey): ConnectedConsent? {
    if (sources.connected.cached(key) == null) {
        debug("consent not known yet for the connected page")
        // The answer is kept by the repository, which also logs a failure.
        val _ = sources.connected.refresh(key)
    }
    return sources.connected.cached(key)?.consent
}
