package zone.thewired.droid.feature.autoscrobble

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.listens.ListenDelivery
import zone.thewired.droid.core.data.listens.ListenQueue
import zone.thewired.droid.core.data.listens.PendingListen
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "ListenPrompt"

/** How long the prompt stays hot after the last collector leaves, so a rotation does not reload it. */
private const val STOP_TIMEOUT_MILLIS = 5_000L

/**
 * Shows the oldest listen waiting to be checked and posts or skips it; also tells [AppVisibility] when the app is in
 * front.
 */
@HiltViewModel
public class ListenPromptViewModel
    @Inject
    constructor(
        /** Where listens wait. */
        private val queue: ListenQueue,
        /** Posts the confirmed listens. */
        private val delivery: ListenDelivery,
        /** The signed-in accounts, for their handles. */
        accounts: AccountRepository,
        /** Told whether the app is in front of the reader. */
        private val visibility: AppVisibility,
        /** The app's scope: posting and skipping outlive the pop-up. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) : ViewModel() {
        /** What the reader changed, by listen id. */
        private val edits = MutableStateFlow<Map<String, ScrobbleDraft>>(emptyMap())

        /** The ids of listens the reader put off with back; asked again when the app next comes to the front. */
        private val putOff = MutableStateFlow(emptySet<String>())

        /** The listen behind [prompt] as queued, with the fields the pop-up does not show. */
        private var asked: PendingListen? = null

        /** The listen to check, or null when none waits. */
        public val prompt: StateFlow<ListenPromptUiState?> =
            combine(
                flow = queue.listens,
                flow2 = accounts.accounts,
                flow3 = edits,
                flow4 = putOff,
            ) { listens, signedIn, edited, hidden ->
                val oldest = listens.firstOrNull { !it.isConfirmed && it.id !in hidden }
                asked = oldest
                oldest?.let { promptFor(listen = it, draft = edited[it.id] ?: it.draft, signedIn = signedIn) }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
                initialValue = null,
            )

        /** The reader changed the title. */
        public fun setTitle(text: String) {
            edit { it.copy(title = text) }
        }

        /** The reader changed the artist. */
        public fun setArtist(text: String) {
            edit { it.copy(artist = text) }
        }

        /** The reader changed the album. */
        public fun setAlbum(text: String) {
            edit { it.copy(album = text) }
        }

        /** Posts the listen as edited, to all its accounts. */
        public fun post() {
            val listen = asked ?: return
            val draft = edits.value[listen.id] ?: listen.draft
            if (draft.title.isBlank()) return
            scope.launch {
                debug("posting ${listen.id}")
                queue.confirm(id = listen.id, draft = draft)
                delivery.flush()
                forget(listen.id)
            }
        }

        /** Drops the listen. */
        public fun skip() {
            val listen = asked ?: return
            scope.launch {
                queue.discard(listen.id)
                debug("skipped ${listen.id}")
                forget(listen.id)
            }
        }

        /** The reader pressed back on the shown listen: hides it until the app comes to the front again. */
        public fun later() {
            val listen = asked ?: return
            debug("listen put off")
            putOff.update { it + listen.id }
        }

        /** The app came to the front ([isVisible]) or left it. */
        public fun setVisible(isVisible: Boolean) {
            visibility.update(isShown = isVisible)
            if (isVisible && putOff.value.isNotEmpty()) {
                debug("put-off listens asked again")
                putOff.value = emptySet()
            }
        }

        /** Applies [change] to the draft of the listen being checked, if any. */
        private fun edit(change: (ScrobbleDraft) -> ScrobbleDraft) {
            val listen = asked ?: return
            edits.update { it + (listen.id to change(it[listen.id] ?: listen.draft)) }
        }

        /** Drops what the reader changed in the listen [id], and that they put it off. */
        private fun forget(id: String) {
            edits.update { it - id }
            putOff.update { it - id }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

/** What the pop-up shows for [listen] as [draft], naming those of its accounts that are among [signedIn]. */
internal fun promptFor(
    listen: PendingListen,
    draft: ScrobbleDraft,
    signedIn: List<StoredAccount>,
): ListenPromptUiState =
    ListenPromptUiState(
        id = listen.id,
        title = draft.title,
        artist = draft.artist,
        album = draft.album,
        accounts =
            signedIn
                .asSequence()
                .filter { it.key.storageKey in listen.accounts }
                .map { it.handle.toString() }
                .toList(),
    )
