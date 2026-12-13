package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import zone.thewired.droid.core.data.timeline.HomeMarkerSync
import zone.thewired.droid.core.data.timeline.PlaceJump
import zone.thewired.droid.core.data.timeline.TimelineAnchors
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.TimelineKeyOrder
import zone.thewired.droid.core.model.isNewer
import zone.thewired.droid.core.protocol.session.TimelineKind
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How long the reader must stop scrolling before the place is saved. */
private val SAVE_PLACE_AFTER: Duration = 1.seconds

/** How long opening waits for the server's marker before it goes by the device's place alone. */
private val MARKER_WAIT: Duration = 5.seconds

/**
 * The reader's place in the saved home timeline of [account]: offers the remembered post to the screen
 * through [state] when the screen opens on home, and saves the post at the top as the screen reports
 * it. The remembered post is the newer of the device's and the server's marker, and every saved one goes to
 * the marker too. When the app asks to go to a place read on another device, the screen with the timeline
 * switcher shows home and is offered that place. Its work runs in [scope] and its steps are noted through
 * [debug].
 */
internal class ReadingPlace(
    /** The account whose place this is, or null when its key does not parse; then nothing is read or saved. */
    private val account: AccountKey?,
    /** Where the place is kept on the device. */
    private val anchors: TimelineAnchors,
    /** Where the place is kept on the server. */
    private val markers: HomeMarkerSync,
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

    /** Offers the saved place while home is shown, until the screen restores it or a jump replaces it. */
    private var offering: Job? = null

    init {
        account?.let { key ->
            if (state.value.kind.isSwitchable()) scope.launch { restoreThenFollow(key) }
            savePlaces(key)
        }
    }

    /** The screen has brought the saved place back, or given up on it. */
    fun onRestored() {
        offering?.cancel()
        state.update { it.copy(restoreKey = null) }
        isPlaceSettled = true
        debug("saved place restored")
    }

    /** The post [postKey] is now at the top of the screen; null means the timeline's top. */
    fun onTopPost(postKey: String?) {
        if (!isPlaceSettled || state.value.kind != TimelineKind.Home) return
        topPosts.trySend(postKey)
    }

    /**
     * Brings back the saved place of the account [key] when the screen opens on home, then goes wherever the app
     * asks to, one jump after another.
     */
    private suspend fun restoreThenFollow(key: AccountKey) {
        if (!isPlaceSettled) restorePlace(key)
        markers.jumps.forAccount(key).collect { goTo(it) }
    }

    /** Looks up the saved places of the account [key] and offers the newer one to the screen. */
    private suspend fun restorePlace(key: AccountKey) {
        val anchor = anchors.anchor(account = key, timeline = HOME_CACHE_KEY)
        debug("saved place ${if (anchor == null) "absent" else "present"}")
        val marker =
            withTimeoutOrNull(MARKER_WAIT) { markers.marker(key) }
                ?.takeIf { TimelineKeyOrder.isNewer(key = it.lastReadId, than = anchor) }
        if (marker != null) {
            debug("server place is newer, version ${marker.version}")
            markers.handled.save(account = key, version = marker.version)
        }
        val place = marker?.lastReadId ?: anchor
        if (place == null) {
            isPlaceSettled = true
        } else {
            offering = scope.launch { offerOnHome(place = place, version = marker?.version) }
        }
    }

    /**
     * Offers the screen [place], of the marker [version], while it shows home, and withdraws it while it shows
     * another timeline, as the account may open on one. Coming back, the list starts anew, so the place is never
     * looked for among that timeline's posts.
     */
    private suspend fun offerOnHome(
        place: String,
        version: Long?,
    ) {
        var isWithdrawn = false
        state
            .map { it.kind == TimelineKind.Home }
            .distinctUntilChanged()
            .collect { isHome ->
                val isBack = isHome && isWithdrawn
                state.update { shown ->
                    shown.copy(
                        restoreKey = place.takeIf { isHome },
                        markerVersion = version,
                        listGeneration = if (isBack) shown.listGeneration + 1 else shown.listGeneration,
                    )
                }
                isWithdrawn = !isHome
                if (isWithdrawn) debug("saved place waits for home")
            }
    }

    /**
     * Shows the home timeline and offers the screen the place of [jump]. Coming from another timeline, the list
     * starts anew, so the place is never looked for among that timeline's posts.
     */
    private fun goTo(jump: PlaceJump) {
        debug("going to the place read elsewhere, version ${jump.version}")
        offering?.cancel()
        isPlaceSettled = false
        state.update { shown ->
            val isElsewhere = shown.kind != TimelineKind.Home
            shown.copy(
                kind = TimelineKind.Home,
                restoreKey = jump.entryId,
                markerVersion = jump.version,
                listGeneration = if (isElsewhere) shown.listGeneration + 1 else shown.listGeneration,
            )
        }
    }

    /** Saves each reported place of the account [key] once no other has followed it for a while. */
    @OptIn(FlowPreview::class)
    private fun savePlaces(key: AccountKey) {
        scope.launch {
            topPosts.receiveAsFlow().debounce(SAVE_PLACE_AFTER).collect { postKey ->
                anchors.saveAnchor(account = key, timeline = HOME_CACHE_KEY, postKey = postKey)
                debug("place saved: ${if (postKey == null) "top" else "a post"}")
                // The top has no entry id the server could keep, so it is not sent there.
                if (postKey != null) markers.save(account = key, entryId = postKey)
            }
        }
    }
}
