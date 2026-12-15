package zone.thewired.droid.feature.timeline.impressions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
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

/** How long measured impressions wait before they are handed on. */
private val UPLOAD_INTERVAL = 1.minutes

/**
 * Whether what the reader is shown is measured, to remember on the phone what they saw: only on the Connected
 * timeline, for a reader who chose to have one.
 */
internal fun TimelineUiState.isSeenKept(): Boolean =
    kind == TimelineKind.Connected && connectedPreferences?.consent.keepsSeen()

/** Whether this choice has the phone remember what was seen: any choice to have a Connected timeline. */
internal fun ConnectedConsent?.keepsSeen(): Boolean = this != null && this != ConnectedConsent.Off

/**
 * Whether what is measured is also sent or kept for learning: only on the Connected timeline, for a reader who
 * lets the server or the phone learn.
 */
internal fun TimelineUiState.isMeasured(): Boolean {
    val consent = connectedPreferences?.consent
    val isLetIn = consent == ConnectedConsent.Learning || consent == ConnectedConsent.Device
    return kind == TimelineKind.Connected && isLetIn
}

/** Whether what was measured stays on the phone, because the phone ranks for this reader. */
internal fun TimelineUiState.isKeptOnDevice(): Boolean = connectedPreferences?.consent == ConnectedConsent.Device

/**
 * Measures what a reader is shown on the Connected timeline, as [state] says, with [clock], and hands it on at most
 * once a minute, when the app goes to the background and when the timeline is left. Every measure goes to
 * [recordSeen]. A learning reader's measures are also sent through [session]; those of a reader ranked on the phone
 * go to [recordDevice] and are never sent. Work runs in [scope] and is noted through [debug]. A failed batch is
 * dropped: the server treats impressions as a sample. Call it from the main thread only.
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
    /** Keeps on the phone how long a post was in view. */
    private val recordDevice: suspend (postId: String, dwellMillis: Long) -> Unit,
    /** Remembers on the phone which posts were seen. */
    private val recordSeen: suspend (List<Impression>) -> Unit,
) {
    /** Measures the dwell. */
    private val tracker = ImpressionTracker(clock)

    /** The minute-by-minute handing on, or null before anything was measured. */
    private var uploads: Job? = null

    /**
     * Watches for the measuring to stop, to leave the phone or to start being learned from, to hand on what was
     * measured until then.
     */
    fun start() {
        // Watched first, so that what the phone measured is kept before anything else is done with it.
        scope.launch {
            state
                .map { it.isKeptOnDevice() }
                .distinctUntilChanged()
                .drop(1)
                .filterNot { it }
                .collect { setAside(isForDevice = true) }
        }
        // What was measured only to be remembered as seen is never sent or learned from.
        scope.launch {
            state
                .map { it.isMeasured() }
                .distinctUntilChanged()
                .filter { it }
                .collect { setAside(isForDevice = false) }
        }
        scope.launch {
            state
                .map { it.isSeenKept() }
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
        if (!state.value.isSeenKept()) return
        tracker.onLayout(items = items, viewportStart = viewportStart, viewportEnd = viewportEnd)
        // Started here, not with the view model, so nothing waits for readers who are not measured.
        if (uploads?.isActive != true) uploads = scope.launch { handOnEveryInterval() }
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
        if (!state.value.isSeenKept()) return
        action.openedPart()?.let { tracker.markOpened(postId = post.id, part = it) }
    }

    /**
     * Hands on what was measured so far: remembered as seen, then kept on the phone for learning where it ranks,
     * sent where the reader lets the server learn, and nothing more otherwise.
     */
    fun flush() {
        val batch = tracker.drain()
        if (batch.isEmpty()) return
        scope.launch { recordSeen(batch) }
        when (state.value.connectedPreferences?.consent) {
            ConnectedConsent.Device -> {
                keep(batch)
            }

            ConnectedConsent.Learning -> {
                debug("impressions sending: ${batch.size}")
                scope.launch { send(batch) }
            }

            ConnectedConsent.Off, ConnectedConsent.Connected, null -> {
                debug("impressions kept on the phone only")
            }
        }
    }

    /** Hands on what was measured every [UPLOAD_INTERVAL], for as long as the reader is measured. */
    private suspend fun handOnEveryInterval() {
        while (state.value.isSeenKept()) {
            delay(UPLOAD_INTERVAL)
            flush()
        }
    }

    /** Stops counting what is on screen and hands on what was counted. */
    private fun stopMeasuring() {
        tracker.onLayout(items = emptyList(), viewportStart = 0, viewportEnd = 0)
        flush()
    }

    /** Keeps [batch] on the phone. */
    private fun keep(batch: List<Impression>) {
        debug("impressions kept on the device: ${batch.size}")
        batch.forEach { impression ->
            scope.launch { recordDevice(impression.postId, impression.dwellMillis) }
        }
    }

    /**
     * Remembers as seen what was measured under a choice that lets none of it be sent, keeps it for learning on the
     * phone too where [isForDevice], and forgets it, so that none of it can be sent afterwards.
     */
    private fun setAside(isForDevice: Boolean) {
        val batch = tracker.drain()
        if (batch.isNotEmpty()) scope.launch { recordSeen(batch) }
        if (isForDevice) keep(batch)
        // What was too short to keep is forgotten too, so later dwell is not added to it and sent.
        tracker.forget()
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
