package zone.thewired.droid.feature.timeline.impressions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.Impression
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.feature.timeline.TimelineUiState
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/** How long measured impressions wait before they are sent. */
private val UPLOAD_INTERVAL = 1.minutes

/** Whether what the reader is shown is measured: only for a learning reader on the Connected timeline. */
internal fun TimelineUiState.isLearning(): Boolean =
    kind == TimelineKind.Connected && connectedPreferences?.consent == ConnectedConsent.Learning

/**
 * Measures what a learning reader is shown on the Connected timeline, as [state] says, with [clock], and sends it
 * through [session] at most once a minute, when the app goes to the background and when the timeline is left.
 * Work runs in [scope] and is noted through [debug]. A failed batch is dropped: the server treats impressions as a
 * sample. Call it from the main thread only.
 */
internal class ImpressionReporter(
    /** What the screen shows; says which timeline it is and what the reader agreed to. */
    private val state: StateFlow<TimelineUiState>,
    /** The account's session, or null when it is gone. */
    private val session: Deferred<AccountSession?>,
    clock: Clock,
    /** Where the waiting and the sending run. */
    private val scope: CoroutineScope,
    /** Notes one step for failure reports. */
    private val debug: (String) -> Unit,
) {
    /** Measures the dwell. */
    private val tracker = ImpressionTracker(clock)

    /** The minute-by-minute sending, or null before anything was measured. */
    private var uploads: Job? = null

    /** Watches for the measuring to stop, to send what was measured until then. */
    fun start() {
        scope.launch {
            state
                .map { it.isLearning() }
                .distinctUntilChanged()
                .filterNot { it }
                .collect { stopMeasuring() }
        }
    }

    /** The list was laid out with [items] between [viewportStart] and [viewportEnd]. */
    fun onLayout(
        items: List<VisibleItem>,
        viewportStart: Int,
        viewportEnd: Int,
    ) {
        if (!state.value.isLearning()) return
        tracker.onLayout(items = items, viewportStart = viewportStart, viewportEnd = viewportEnd)
        // Started here, not with the view model, so nothing waits for readers who are not measured.
        if (uploads?.isActive != true) uploads = scope.launch { sendEveryInterval() }
    }

    /** The app came to the front ([isInFront] true) or went to the background. */
    fun onForeground(isInFront: Boolean) {
        tracker.onForeground(isInFront)
        if (!isInFront) flush()
    }

    /** The reader did [action] on [post]. */
    fun onAction(
        post: Post,
        action: PostAction,
    ) {
        if (!state.value.isLearning()) return
        action.openedPart()?.let { tracker.markOpened(postId = post.id, part = it) }
    }

    /** Sends what was measured so far, unless the reader no longer lets the server learn. */
    fun flush() {
        val batch = tracker.drain()
        if (batch.isEmpty()) return
        if (state.value.connectedPreferences?.consent != ConnectedConsent.Learning) {
            debug("impressions dropped: the reader is not learning")
            return
        }
        debug("impressions sending: ${batch.size}")
        scope.launch { send(batch) }
    }

    /** Sends what was measured every [UPLOAD_INTERVAL], for as long as the reader is measured. */
    private suspend fun sendEveryInterval() {
        while (state.value.isLearning()) {
            delay(UPLOAD_INTERVAL)
            flush()
        }
    }

    /** Stops counting what is on screen and sends what was counted. */
    private fun stopMeasuring() {
        tracker.onLayout(items = emptyList(), viewportStart = 0, viewportEnd = 0)
        flush()
    }

    /** Sends [batch] and notes what came of it. */
    private suspend fun send(batch: List<Impression>) {
        val outcome = session.await()?.run { discovery.reportImpressions(batch) }
        debug(outcome.describeUpload())
    }
}

/** The part of a post this action opens, or null when it opens none. */
internal fun PostAction.openedPart(): OpenedPart? =
    when {
        this == PostAction.OpenThread -> OpenedPart.Thread
        this is PostAction.OpenMedia -> OpenedPart.Media
        this is PostAction.OpenAuthor -> OpenedPart.Profile
        this is PostAction.OpenLink -> OpenedPart.Link
        else -> null
    }

/** What the log says sending impressions gave; null means there was no session to send with. */
internal fun Outcome<Int>?.describeUpload(): String =
    when (this) {
        null -> "impressions dropped: no session"
        is Outcome.Success -> "impressions accepted: $value"
        is Outcome.Failure -> "impressions failed: $error"
    }
