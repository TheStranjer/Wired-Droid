package zone.thewired.droid.feature.scrobble

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.trackinfo.LookupResult
import zone.thewired.droid.core.trackinfo.TrackGuess
import zone.thewired.droid.core.trackinfo.TrackLookupChain

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ScrobbleViewModel"

/**
 * Holds the form of one listen of one account: the pasted link, what it plays, who may see it and whether it
 * is being sent. It is built with the account's `storageKey` and a link to look up at once, or null when
 * there is none.
 */
@HiltViewModel(assistedFactory = ScrobbleViewModel.Factory::class)
public class ScrobbleViewModel
    @AssistedInject
    constructor(
        @Assisted("account") account: String,
        @Assisted("link") link: String?,
        sessions: SessionProvider,
        accounts: AccountRepository,
        private val lookups: TrackLookupChain,
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account and an optional shared link; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model that scrobbles as the account [account], starting from [link]. */
            public fun create(
                @Assisted("account") account: String,
                @Assisted("link") link: String?,
            ): ScrobbleViewModel
        }

        /** The form besides its text fields. */
        private val mutableState = MutableStateFlow(ScrobbleUiState())

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<ScrobbleEvent>(Channel.BUFFERED)

        /** The key of the account that scrobbles, or null when [account] is malformed. */
        private val key: AccountKey? = AccountKey.parse(account)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { key?.let { sessions.session(it) } }

        /** The stored account, which knows the server's capabilities, or null when it is gone. */
        private val accountLookup: Deferred<StoredAccount?> =
            viewModelScope.async { key?.let { wanted -> accounts.accounts.first().firstOrNull { it.key == wanted } } }

        /** Tells the latest asker of [reportSending] about changes; null until one asks. */
        private var sendingReport: Job? = null

        /** The link to what is playing; the screen's field edits it directly. */
        public val linkField: TextFieldState = TextFieldState()

        /** The title as it is typed. */
        public val titleField: TextFieldState = TextFieldState()

        /** The artist as it is typed. */
        public val artistField: TextFieldState = TextFieldState()

        /** The album as it is typed. */
        public val albumField: TextFieldState = TextFieldState()

        /** The length as it is typed. */
        public val lengthField: TextFieldState = TextFieldState()

        /** The form as the screen shows it; its title and length mirror [titleField] and [lengthField]. */
        public val state: StateFlow<ScrobbleUiState> = mutableState.asStateFlow()

        /** What the screen should do once, such as closing after a send; each event arrives once. */
        public val events: Flow<ScrobbleEvent> = eventChannel.receiveAsFlow()

        init {
            viewModelScope.launch {
                snapshotFlow { titleField.text.toString() }
                    .collect { typed -> mutableState.update { it.copy(title = typed) } }
            }
            viewModelScope.launch {
                snapshotFlow { lengthField.text.toString() }
                    .collect { typed -> mutableState.update { it.copy(lengthText = typed) } }
            }
            viewModelScope.launch {
                val isSupported = accountLookup.await()?.run { capabilities.has(Capability.Scrobbles) } == true
                debug("account checked, listens supported: $isSupported")
                mutableState.update { it.copy(isSupported = isSupported) }
            }
            if (link != null) {
                linkField.setTextAndPlaceCursorAtEnd(link)
                lookUp()
            }
        }

        /** Looks up what the link plays and fills the fields with it; a blank link or a running lookup does nothing. */
        public fun lookUp() {
            val link = linkField.text.toString()
            if (link.isBlank() || mutableState.value.lookup == LookupState.Looking) return
            mutableState.update { it.copy(lookup = LookupState.Looking) }
            debug("lookup requested")
            viewModelScope.launch {
                val outcome =
                    when (val result = lookups.lookup(link)) {
                        is LookupResult.Found -> fill(result.guess)
                        is LookupResult.NotHandled -> LookupState.Unknown
                        is LookupResult.Failed -> LookupState.Failed
                    }
                debug("lookup finished: $outcome")
                mutableState.update { it.copy(lookup = outcome) }
            }
        }

        /** Picks [visibility] for the listen, when a listen can have it. */
        public fun selectVisibility(visibility: Visibility) {
            if (visibility in SCROBBLE_VISIBILITIES) mutableState.update { it.copy(visibility = visibility) }
        }

        /** Posts the listen, if it may be; success closes the screen, failure keeps the form and tells the reader. */
        public fun send() {
            val shown = mutableState.value
            if (!shown.canSend()) return
            mutableState.update { it.copy(isSending = true) }
            val draft =
                ScrobbleDraft(
                    title = shown.title.trim(),
                    artist = artistField.text.toString().trim(),
                    album = albumField.text.toString().trim(),
                    lengthMillis = parseLength(shown.lengthText),
                    externalLink = linkField.text.toString().trim(),
                    visibility = shown.visibility,
                )
            debug("send requested (${draft.visibility})")
            viewModelScope.launch {
                val outcome =
                    sessionLookup.await()?.run { scrobbles.scrobble(draft) }
                        ?: Outcome.Failure(SessionError.Unauthorized)
                debug("send finished: ${outcome::class.simpleName.orEmpty()}")
                mutableState.update { it.copy(isSending = false) }
                eventChannel.trySend(
                    when (outcome) {
                        is Outcome.Success -> ScrobbleEvent.Sent(outcome.value)
                        is Outcome.Failure -> ScrobbleEvent.ShowError(outcome.error)
                    },
                )
            }
        }

        /**
         * Tells [onChange], now and after each change, whether the listen is being sent. It goes on while the
         * form is hidden, until the view model is cleared; a new call replaces the one told before.
         */
        internal fun reportSending(onChange: (Boolean) -> Unit) {
            sendingReport?.cancel()
            sendingReport =
                viewModelScope.launch {
                    mutableState
                        .map { it.isSending }
                        .distinctUntilChanged()
                        .collect { isSending ->
                            debug("sending changed: $isSending")
                            onChange(isSending)
                        }
                }
        }

        /** Writes [guess] into the fields and answers the lookup state that says so. */
        private fun fill(guess: TrackGuess): LookupState {
            titleField.setTextAndPlaceCursorAtEnd(guess.title)
            artistField.setTextAndPlaceCursorAtEnd(guess.artist.orEmpty())
            albumField.setTextAndPlaceCursorAtEnd(guess.album.orEmpty())
            lengthField.setTextAndPlaceCursorAtEnd(guess.lengthMillis?.let(::formatLength).orEmpty())
            linkField.setTextAndPlaceCursorAtEnd(guess.externalLink)
            return LookupState.Filled(source = guess.source, isArtistGuessed = guess.isArtistGuessed)
        }

        /** Writes [message] to the log at the debug level. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
