package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.data.timeline.TimelineCache
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome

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
