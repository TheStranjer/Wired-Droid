package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.timeline.TimelineAnchors
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.TimelineKind
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How long the reader must stop scrolling before the place is saved. */
private val SAVE_PLACE_AFTER: Duration = 1.seconds

/**
 * The reader's place in the saved home timeline of [account]: offers the remembered post to the screen
 * through [state] once, when the screen opens on home, and saves the post at the top as the screen reports
 * it. Its work runs in [scope] and its steps are noted through [debug].
 */
internal class ReadingPlace(
    /** The account whose place this is, or null when its key does not parse; then nothing is read or saved. */
    private val account: AccountKey?,
    /** Where the place is kept. */
    private val anchors: TimelineAnchors,
    /** The screen's state, which says what is shown and carries the place to restore. */
    private val state: MutableStateFlow<TimelineUiState>,
    /** Where the lookup and the saving run. */
    private val scope: CoroutineScope,
    /** Writes one step to the log. */
    private val debug: (String) -> Unit,
) {
    /** The post at the top of the screen, as the screen reports it; saved after a pause. */
    private val topPosts = Channel<String?>(Channel.CONFLATED)

    /** Whether the saved place has been looked up and, if there was one, brought back; reports wait until then. */
    private var isPlaceSettled = account == null || state.value.kind != TimelineKind.Home

    init {
        account?.let { key ->
            if (!isPlaceSettled) restorePlace(key)
            savePlaces(key)
        }
    }

    /** The screen has brought the saved place back, or given up on it. */
    fun onRestored() {
        state.update { it.copy(restoreKey = null) }
        isPlaceSettled = true
        debug("saved place restored")
    }

    /** The post [postKey] is now at the top of the screen; null means the timeline's top. */
    fun onTopPost(postKey: String?) {
        if (!isPlaceSettled || state.value.kind != TimelineKind.Home) return
        topPosts.trySend(postKey)
    }

    /** Looks up the saved place of the account [key] and offers it to the screen. */
    private fun restorePlace(key: AccountKey) {
        scope.launch {
            val anchor = anchors.anchor(account = key, timeline = HOME_CACHE_KEY)
            debug("saved place ${if (anchor == null) "absent" else "present"}")
            if (anchor == null) isPlaceSettled = true else state.update { it.copy(restoreKey = anchor) }
        }
    }

    /** Saves each reported place of the account [key] once no other has followed it for a while. */
    @OptIn(FlowPreview::class)
    private fun savePlaces(key: AccountKey) {
        scope.launch {
            topPosts.receiveAsFlow().debounce(SAVE_PLACE_AFTER).collect { postKey ->
                anchors.saveAnchor(account = key, timeline = HOME_CACHE_KEY, postKey = postKey)
                debug("place saved: ${if (postKey == null) "top" else "a post"}")
            }
        }
    }
}
