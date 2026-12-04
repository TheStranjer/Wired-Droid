package zone.thewired.droid.feature.compose

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.datastore.DraftStore
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "DraftsViewModel"

/** Lists the kept drafts of the account whose `storageKey` is [account], and deletes them on request. */
@HiltViewModel(assistedFactory = DraftsViewModel.Factory::class)
public class DraftsViewModel
    @AssistedInject
    constructor(
        @Assisted private val account: String,
        private val drafts: DraftStore,
        accounts: AccountRepository,
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds the view model of an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the account [account]. */
            public fun create(account: String): DraftsViewModel
        }

        /** The list as it changes. */
        private val mutableState = MutableStateFlow(DraftsUiState())

        /** The list as the screen shows it. */
        public val state: StateFlow<DraftsUiState> = mutableState.asStateFlow()

        init {
            viewModelScope.launch {
                drafts.drafts(account).collect { list ->
                    debug("drafts arrived: ${list.size}")
                    mutableState.update { it.copy(drafts = list, isLoading = false) }
                }
            }
            viewModelScope.launch {
                val key = AccountKey.parse(account)
                val handle =
                    accounts.accounts
                        .first()
                        .firstOrNull { it.key == key }
                        ?.handle
                mutableState.update { it.copy(accountHandle = handle?.toString()) }
            }
        }

        /** Asks the reader to confirm deleting the draft kept under [context]. */
        public fun askDelete(context: String) {
            mutableState.update { it.copy(pendingDelete = context) }
        }

        /** Keeps the draft the reader asked to delete. */
        public fun cancelDelete() {
            mutableState.update { it.copy(pendingDelete = null) }
        }

        /** Deletes the draft the reader confirmed; the list follows the store. */
        public fun confirmDelete() {
            val context = mutableState.value.pendingDelete ?: return
            mutableState.update { it.copy(pendingDelete = null) }
            debug("draft delete confirmed ($context)")
            viewModelScope.launch { drafts.delete(account = account, context = context) }
        }

        /** Writes [message] to the log at the debug level. */
        private fun debug(message: String) {
            log.log(LogLevel.Debug, LOG_TAG, message)
        }
    }
