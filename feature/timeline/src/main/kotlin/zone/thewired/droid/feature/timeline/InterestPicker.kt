package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.DiscoveryApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The most trending tags the picker offers. */
private const val MAX_TAGS = 12

/**
 * Offers the reader who follows no tags some trending ones to follow, once per view model, through [state]; follows
 * the picked ones through the account's [session]. [onFollowed] runs after every picked tag was followed, [onError]
 * when one could not be. Work runs in [scope]; the steps are noted through [debug].
 */
internal class InterestPicker(
    /** The timeline's state, whose `interests` this class keeps. */
    private val state: MutableStateFlow<TimelineUiState>,
    /** The account's session, or null when it is gone. */
    private val session: Deferred<AccountSession?>,
    /** Where the work runs; the view model's scope. */
    private val scope: CoroutineScope,
    /** Writes one step to the log. */
    private val debug: (String) -> Unit,
    /** Runs once the picked tags are followed. */
    private val onFollowed: () -> Unit,
    /** Runs with the reason a tag could not be followed. */
    private val onError: (SessionError) -> Unit,
) {
    /** Whether the picker was already offered (or not) in this view model's life. */
    private var hasOffered = false

    /** Offers the picker if the reader follows no tags and the server has trending ones; only the first call counts. */
    fun offer() {
        if (hasOffered) return
        hasOffered = true
        scope.launch { offerFrom(session.await()?.discovery) }
    }

    /** Picks [tag] if it is not picked, else unpicks it. */
    fun toggle(tag: String) {
        state.update { shown ->
            shown.copy(interests = shown.interests?.let { it.copy(chosen = it.chosen.toggled(tag)) })
        }
    }

    /** Follows the picked tags, unless none is picked or they are being followed already. */
    fun follow() {
        val picker = state.value.interests ?: return
        if (picker.chosen.isEmpty() || picker.isFollowing) return
        state.update { it.copy(interests = picker.copy(isFollowing = true)) }
        scope.launch { followAll(picker.chosen.toList()) }
    }

    /** Hides the picker. */
    fun skip() {
        debug("interests skipped")
        state.update { it.copy(interests = null) }
    }

    /** Shows the server's trending tags as the picker when the reader follows none. */
    private suspend fun offerFrom(discovery: DiscoveryApi?) {
        debug("interests requested")
        val followed = discovery?.followedTags()
        if (discovery == null || followed !is Outcome.Success || followed.value.isNotEmpty()) {
            debug("interests not offered: tags followed or unknown")
            return
        }
        val tags = (discovery.trendingTags() as? Outcome.Success)?.value.orEmpty().take(MAX_TAGS)
        debug("trending tags arrived: ${tags.size}")
        if (tags.isNotEmpty()) state.update { it.copy(interests = InterestPickerState(tags = tags)) }
    }

    /** Follows [tags] one by one, stopping at the first failure, then hides the picker or says what went wrong. */
    private suspend fun followAll(tags: List<String>) {
        debug("following ${tags.size} interests")
        val discovery = session.await()?.discovery
        val error = if (discovery == null) SessionError.Unauthorized else firstFailure(discovery, tags)
        if (error == null) {
            debug("interests followed")
            state.update { it.copy(interests = null) }
            onFollowed()
        } else {
            debug("following interests failed: $error")
            state.update { shown -> shown.copy(interests = shown.interests?.copy(isFollowing = false)) }
            onError(error)
        }
    }

    /** Follows each of [tags] through [discovery] and gives the first failure, or null when all were followed. */
    private suspend fun firstFailure(
        discovery: DiscoveryApi,
        tags: List<String>,
    ): SessionError? {
        for (tag in tags) {
            val outcome = discovery.followTag(tag)
            if (outcome is Outcome.Failure) return outcome.error
        }
        return null
    }
}

/** This set with [tag] added, or removed when it was there. */
internal fun Set<String>.toggled(tag: String): Set<String> = if (tag in this) this - tag else this + tag
