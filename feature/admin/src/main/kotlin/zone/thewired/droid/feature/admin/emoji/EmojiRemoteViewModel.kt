package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.LoadStates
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminEmojiPacksApi
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "EmojiRemoteViewModel"

/** No packs and nothing left to load: what is listed before the first browse. */
internal fun nothingBrowsed(): PagingData<AdminEmojiPack> {
    val done = LoadState.NotLoading(endOfPaginationReached = true)
    return PagingData.empty(sourceLoadStates = LoadStates(refresh = done, prepend = done, append = done))
}

/** The shape of a remote page's [outcome] for the log. */
internal fun describeRemotePage(outcome: Outcome<Page<AdminEmojiPack>>): String =
    when (outcome) {
        is Outcome.Success -> {
            val next = if (outcome.value.next == null) "absent" else "present"
            "remote packs arrived: ${outcome.value.items.size}, next $next"
        }

        is Outcome.Failure -> {
            "remote packs failed: ${outcome.error}"
        }
    }

/** Gets emoji packs into an account's server: from another server, from the server's disk, or from a zip. */
@HiltViewModel(assistedFactory = EmojiRemoteViewModel.Factory::class)
public class EmojiRemoteViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        sessions: SessionProvider,
        /** Opens the zip archives the admin picks. */
        private val reader: AdminFileReader,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model that gets emoji packs for an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model that gets packs for the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
            ): EmojiRemoteViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The state as it changes. */
        private val mutableState = MutableStateFlow(EmojiRemoteUiState())

        /** The server typed to browse. */
        public val serverField: TextFieldState = TextFieldState()

        /** The name typed for a pack uploaded as a zip. */
        public val archiveName: TextFieldState = TextFieldState()

        /** What is going on. */
        public val state: StateFlow<EmojiRemoteUiState> = mutableState.asStateFlow()

        /** The packs [EmojiRemoteUiState.server] shares, page by page; empty before the first browse. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val packs: Flow<PagingData<AdminEmojiPack>> =
            mutableState
                .map { it.server }
                .distinctUntilChanged()
                .flatMapLatest { server -> pagesOf(server) }
                .cachedIn(viewModelScope)

        /** Lists the packs of the server in [serverField]; a blank field does nothing. */
        public fun browse() {
            val server = serverField.text.toString().trim()
            if (server.isEmpty()) return
            debug("browse $server")
            mutableState.update { it.copy(server = server, error = null) }
        }

        /** Downloads [pack] from the browsed server into this one as [saveAs] (blank keeps its name). */
        public fun download(
            pack: AdminEmojiPack,
            saveAs: String,
        ) {
            val server = state.value.server ?: return
            val target = saveAs.trim().ifEmpty { pack.name }
            val onDone = { _: Unit -> mutableState.update { it.copy(added = target) } }
            change(what = "download ${pack.name}", onDone = onDone) {
                download(server = server, name = pack.name, saveAs = target)
            }
        }

        /** Registers the packs on the server's disk that it does not know yet. */
        public fun importFromDisk() {
            val onDone = { names: List<String> ->
                debug("import from disk registered: ${names.size}")
                mutableState.update { it.copy(imported = names) }
            }
            change(what = "import from disk", onDone = onDone) { importFromDisk() }
        }

        /** Uploads the zip at [uri] as a pack named [archiveName]; a blank name does nothing. */
        public fun uploadArchive(uri: String) {
            if (mutableState.value.isBusy) return
            val name = archiveName.text.toString().trim()
            if (name.isEmpty()) return
            debug("archive read requested")
            mutableState.update { it.copy(isBusy = true) }
            viewModelScope.launch { uploadRead(uri = uri, name = name) }
        }

        /** Forgets the notices, the problem and the error. */
        public fun dismiss() {
            debug("notices dismissed")
            mutableState.update { it.copy(added = null, imported = null, problem = null, error = null) }
        }

        /** The pages of the packs [server] shares; none before the first browse. */
        private fun pagesOf(server: String?): Flow<PagingData<AdminEmojiPack>> =
            if (server == null) {
                flowOf(nothingBrowsed())
            } else {
                sessionPager { cursor -> loadRemote(server = server, cursor = cursor) }.flow
            }

        /** One page, from [cursor], of the packs [server] shares; signed out without a session. */
        private suspend fun loadRemote(
            server: String,
            cursor: Cursor?,
        ): Outcome<Page<AdminEmojiPack>> {
            debug("remote packs requested: $server, ${cursor?.value ?: "start"}")
            val outcome =
                sessionLookup.await()?.run { admin.emojiPacks.remotePacks(server = server, cursor = cursor) }
                    ?: Outcome.Failure(SessionError.Unauthorized)
            debug(describeRemotePage(outcome))
            return outcome
        }

        /** Reads the file at [uri] and, when it can be read, uploads it as the pack [name]. */
        private suspend fun uploadRead(
            uri: String,
            name: String,
        ) {
            val file = reader.read(uri)
            if (file == null) {
                debug("archive unreadable")
                mutableState.update { it.copy(isBusy = false, problem = EmojiPackProblem.UnreadableFile) }
                return
            }
            debug("archive read")
            mutableState.update { it.copy(isBusy = false) }
            val onDone = { _: Unit ->
                mutableState.update { it.copy(added = name) }
                archiveName.clearText()
            }
            change(what = "upload archive", onDone = onDone) { uploadArchive(name = name, archive = file) }
        }

        /**
         * Runs [request] on the server's emoji packs unless another change is on its way; [what] names it in the log;
         * [onDone] gets the answer after it succeeded. Without a session the account counts as signed out.
         */
        private fun <T> change(
            what: String,
            onDone: (T) -> Unit,
            request: suspend AdminEmojiPacksApi.() -> Outcome<T>,
        ) {
            if (mutableState.value.isBusy) return
            debug("$what requested")
            mutableState.update { it.copy(isBusy = true) }
            viewModelScope.launch {
                val answer =
                    sessionLookup.await()?.run { admin.emojiPacks.request() }
                        ?: Outcome.Failure(SessionError.Unauthorized)
                when (answer) {
                    is Outcome.Success -> {
                        debug("$what done")
                        mutableState.update { it.copy(isBusy = false, error = null) }
                        onDone(answer.value)
                    }

                    is Outcome.Failure -> {
                        debug("$what failed: ${answer.error}")
                        mutableState.update { it.copy(isBusy = false, error = answer.error) }
                    }
                }
            }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
