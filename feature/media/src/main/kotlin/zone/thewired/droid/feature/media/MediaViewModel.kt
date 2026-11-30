package zone.thewired.droid.feature.media

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "MediaViewModel"

/**
 * Holds the media of one post of one account: it fetches the post through the account's session and
 * says what the viewer shows. It is built with the account's `storageKey`, the post's id and the
 * position of the attachment to start at.
 */
@HiltViewModel(assistedFactory = MediaViewModel.Factory::class)
public class MediaViewModel
    @AssistedInject
    constructor(
        @Assisted("account") private val account: String,
        @Assisted("postId") private val postId: String,
        @Assisted private val initialIndex: Int,
        private val sessions: SessionProvider,
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for a post of an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the media of the post [postId] of the account whose key is [account]. */
            public fun create(
                @Assisted("account") account: String,
                @Assisted("postId") postId: String,
                initialIndex: Int,
            ): MediaViewModel
        }

        /** What the viewer shows now. */
        private val mutableState = MutableStateFlow<MediaUiState>(MediaUiState.Loading)

        /** What the viewer shows. */
        public val state: StateFlow<MediaUiState> = mutableState.asStateFlow()

        init {
            load()
        }

        /** Fetches the post again after a failure; while it loads or once it is loaded this does nothing. */
        public fun retry() {
            if (mutableState.value is MediaUiState.Failed) load()
        }

        /** Starts fetching the post and publishes what came of it. */
        private fun load() {
            mutableState.value = MediaUiState.Loading
            debug("load requested (post $postId, index $initialIndex)")
            viewModelScope.launch { mutableState.value = fetch() }
        }

        /** The post's media through the account's session; without a session the account counts as signed out. */
        private suspend fun fetch(): MediaUiState {
            val session = AccountKey.parse(account)?.let { sessions.session(it) }
            if (session == null) return failed(SessionError.Unauthorized)
            return when (val outcome = session.timelines.thread(postId)) {
                is Outcome.Failure -> failed(outcome.error)
                is Outcome.Success -> loaded(outcome.value.focus.media)
            }
        }

        /** The loaded state for [media], or a failure when the post has none. */
        private fun loaded(media: List<MediaAttachment>): MediaUiState {
            if (media.isEmpty()) return failed(SessionError.NotFound)
            debug("post arrived: ${media.size} attachments")
            return MediaUiState.Loaded(
                media = media,
                initialIndex = initialIndex.coerceIn(minimumValue = 0, maximumValue = media.lastIndex),
            )
        }

        /** The failed state for [error], noted in the log. */
        private fun failed(error: SessionError): MediaUiState {
            debug("load failed: $error")
            return MediaUiState.Failed(error)
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
