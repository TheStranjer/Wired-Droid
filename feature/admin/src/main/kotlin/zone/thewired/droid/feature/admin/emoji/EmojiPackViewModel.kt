package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.map

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The identifier of the assisted pack name argument. */
private const val PACK = "packName"

/** The shape of an emoji page's [outcome] for the log. */
internal fun describeEmojiPage(outcome: Outcome<Page<AdminPackEmoji>>): String =
    when (outcome) {
        is Outcome.Success -> {
            val next = if (outcome.value.next == null) "absent" else "present"
            "emoji page arrived: ${outcome.value.items.size}, next $next"
        }

        is Outcome.Failure -> {
            "emoji page failed: ${outcome.error}"
        }
    }

/** Holds one emoji pack of an account's server and carries out what an admin does to it. */
@HiltViewModel(assistedFactory = EmojiPackViewModel.Factory::class)
public class EmojiPackViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        /** The name of the pack this view model holds. */
        @Assisted(PACK) private val packName: String,
        sessions: SessionProvider,
        /** Opens the images the admin picks. */
        private val reader: AdminFileReader,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for one emoji pack of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the pack [packName] on the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
                @Assisted(PACK) packName: String,
            ): EmojiPackViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** How many times the emoji have been asked to load again. */
        private val refreshes = MutableStateFlow(0)

        /** The state as it changes. */
        private val mutableState = MutableStateFlow(EmojiPackUiState())

        /** Carries out the changes to the pack. */
        private val changes =
            EmojiPackChanges(
                scope = viewModelScope,
                state = mutableState,
                refreshes = refreshes,
                sessionLookup = sessionLookup,
                log = log,
            )

        /** The pack, the share draft and what is going on. */
        public val state: StateFlow<EmojiPackUiState> = mutableState.asStateFlow()

        /** The pack's emoji, page by page, by shortcode; loads again after every change. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val emoji: Flow<PagingData<AdminPackEmoji>> =
            refreshes
                .flatMapLatest { sessionPager { cursor -> loadEmoji(cursor) }.flow }
                .cachedIn(viewModelScope)

        /** The description as edited. */
        public val description: TextFieldState = TextFieldState()

        /** The license as edited. */
        public val license: TextFieldState = TextFieldState()

        /** The homepage as edited. */
        public val homepage: TextFieldState = TextFieldState()

        /** The fallback archive address as edited. */
        public val fallbackSource: TextFieldState = TextFieldState()

        /** The shortcode for the next emoji added. */
        public val newShortcode: TextFieldState = TextFieldState()

        init {
            reload()
        }

        /** Loads the pack again and fills the metadata fields from it. */
        public fun reload() {
            log.debug("pack load requested")
            mutableState.update { it.copy(isLoading = true) }
            viewModelScope.launch {
                when (val outcome = changes.call { pack(packName) }) {
                    is Outcome.Success -> {
                        val pack = outcome.value
                        val metadata = pack.metadata
                        log.debug("pack arrived: ${pack.emojiCount} emoji")
                        mutableState.update { current ->
                            current.copy(
                                pack = pack,
                                isLoading = false,
                                isSharedDraft = metadata.isShared,
                                error = null,
                            )
                        }
                        description.setTextAndPlaceCursorAtEnd(metadata.description)
                        license.setTextAndPlaceCursorAtEnd(metadata.license)
                        homepage.setTextAndPlaceCursorAtEnd(metadata.homepage)
                        fallbackSource.setTextAndPlaceCursorAtEnd(metadata.fallbackSource)
                    }

                    is Outcome.Failure -> {
                        log.debug("pack load failed: ${outcome.error}")
                        mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                    }
                }
            }
        }

        /** Sets the share switch's draft. */
        public fun setShared(isShared: Boolean) {
            log.debug("share draft set: $isShared")
            mutableState.update { it.copy(isSharedDraft = isShared) }
        }

        /** Saves the metadata fields and the share draft. */
        public fun saveMetadata() {
            val metadata =
                AdminEmojiPackMetadata(
                    description = description.text.toString(),
                    license = license.text.toString(),
                    homepage = homepage.text.toString(),
                    fallbackSource = fallbackSource.text.toString(),
                    isShared = state.value.isSharedDraft,
                )
            changes.change(what = "save metadata", onDone = ::reload) {
                updateMetadata(name = packName, metadata = metadata).map { }
            }
        }

        /** Adds the image at [uri] as the emoji [newShortcode]; clears the shortcode once added. */
        public fun addEmoji(uri: String) {
            if (mutableState.value.isBusy) return
            val shortcode = newShortcode.text.toString().trim()
            if (!isValidShortcode(shortcode)) {
                log.debug("add emoji refused: bad shortcode")
                mutableState.update { it.copy(problem = EmojiPackProblem.BadShortcode) }
                return
            }
            log.debug("emoji file read requested")
            mutableState.update { it.copy(isBusy = true) }
            viewModelScope.launch { addRead(uri = uri, shortcode = shortcode) }
        }

        /** Renames [emoji] to [newShortcode]. */
        public fun renameEmoji(
            emoji: AdminPackEmoji,
            newShortcode: String,
        ) {
            val trimmed = newShortcode.trim()
            if (!isValidShortcode(trimmed)) {
                log.debug("rename emoji refused: bad shortcode")
                mutableState.update { it.copy(problem = EmojiPackProblem.BadShortcode) }
                return
            }
            if (trimmed == emoji.shortcode) return
            changes.change(what = "rename emoji", onDone = {}) {
                renameEmoji(pack = packName, emoji = emoji, newShortcode = trimmed)
            }
        }

        /** Deletes the emoji [shortcode]. */
        public fun deleteEmoji(shortcode: String) {
            changes.change(what = "delete emoji", onDone = ::reload) {
                deleteEmoji(pack = packName, shortcode = shortcode)
            }
        }

        /** Deletes the whole pack. */
        public fun deletePack() {
            val onDone = { mutableState.update { it.copy(isDeleted = true) } }
            changes.change(what = "delete pack", onDone = onDone) { delete(packName) }
        }

        /** Forgets the last problem and error. */
        public fun dismissError() {
            log.debug("error dismissed")
            mutableState.update { it.copy(problem = null, error = null) }
        }

        /** One page of the pack's emoji from [cursor]. */
        private suspend fun loadEmoji(cursor: Cursor?): Outcome<Page<AdminPackEmoji>> {
            log.debug("emoji page requested: ${cursor?.value ?: "start"}")
            val outcome = changes.call { emoji(name = packName, cursor = cursor) }
            log.debug(describeEmojiPage(outcome))
            return outcome
        }

        /** Reads the file at [uri] and, when it can be read, adds it as the emoji [shortcode]. */
        private suspend fun addRead(
            uri: String,
            shortcode: String,
        ) {
            val file = reader.read(uri)
            if (file == null) {
                log.debug("emoji file unreadable")
                mutableState.update { it.copy(isBusy = false, problem = EmojiPackProblem.UnreadableFile) }
                return
            }
            log.debug("emoji file read")
            mutableState.update { it.copy(isBusy = false) }
            val onDone = {
                newShortcode.clearText()
                reload()
            }
            changes.change(what = "add emoji", onDone = onDone) {
                addEmoji(pack = packName, shortcode = shortcode, file = file)
            }
        }
    }
