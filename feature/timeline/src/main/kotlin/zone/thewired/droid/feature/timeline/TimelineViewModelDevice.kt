package zone.thewired.droid.feature.timeline

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ui.post.PostAction

/**
 * Whether the phone ranks what is shown: the Connected timeline of a reader who chose that. Until the reader's
 * preferences are read into this state, [known] stands for them.
 */
internal fun TimelineUiState.isDeviceRanked(known: ConnectedPreferences? = null): Boolean =
    kind == TimelineKind.Connected && (connectedPreferences ?: known)?.consent == ConnectedConsent.Device

/**
 * What the posts are read from: each shown kind, with whether the phone ranks it, once per change. [known] is
 * what is already known of the reader's preferences.
 */
internal fun Flow<TimelineUiState>.pageSources(known: ConnectedPreferences?): Flow<Pair<TimelineKind, Boolean>> =
    map { it.kind to it.isDeviceRanked(known) }.distinctUntilChanged()

/**
 * One page of the Connected timeline of the account [key] ranked on the phone, at [cursor]; without a session the
 * account counts as signed out.
 */
internal suspend fun TimelineViewModel.loadDevice(
    key: AccountKey,
    cursor: Cursor?,
): Outcome<Page<Post>> {
    debug("device page requested (${if (cursor == null) "first" else "next"})")
    val session = sessionLookup.await()
    if (session == null) {
        debug("no session for the account")
        return Outcome.Failure(SessionError.Unauthorized)
    }
    val outcome = sources.device.load(session = session, account = key, cursor = cursor)
    debug(outcome.describe())
    if (outcome is Outcome.Success) feed.reconcile(outcome.value.items)
    markNew(cursor = cursor, outcome = outcome)
    return outcome
}

/**
 * First notes that the reader read [post], for every Connected reader who keeps seen posts; then, where the phone
 * ranks the timeline, keeps on the phone that the reader engaged with it by [action]. Call it before the action is
 * carried out, while [post] still says how it was.
 */
internal fun TimelineViewModel.noteEngagement(
    post: Post,
    action: PostAction,
) {
    noteInteraction(post = post, action = action)
    val key = accountKey ?: return
    if (!state.value.isDeviceRanked() || !action.engages(post)) return
    viewModelScope.launch { sources.device.markEngaged(account = key, postId = post.id) }
}

/** Whether this action shows that the reader cares for [post]; taking a like or a boost back does not. */
private fun PostAction.engages(post: Post): Boolean {
    val isNewLike = this == PostAction.ToggleFavourite && !post.isFavourited
    val isNewBoost = this == PostAction.ToggleBoost && !post.isBoosted
    return this == PostAction.Reply || this == PostAction.Quote || isNewLike || isNewBoost
}
