package zone.thewired.droid.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.signout.AccountSignOut
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostingDefaults
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.valueOrNull
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "AccountsViewModel"

/** The answer for an account without a session, which counts as signed out. */
private val SIGNED_OUT = Outcome.Failure(SessionError.Unauthorized)

/** Lists the signed-in accounts, switches and signs them out, and edits the active one's posting defaults. */
@HiltViewModel
public class AccountsViewModel
    @Inject
    constructor(
        /** The accounts on this phone. */
        private val accounts: AccountRepository,
        /** Signs accounts out on their servers, then forgets them. */
        private val signOuts: AccountSignOut,
        /** Opens the active account's session for its posting defaults. */
        private val sessions: SessionProvider,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) : ViewModel() {
        /** The active account's posting defaults as far as they are known. */
        private val defaults = MutableStateFlow(DefaultsState())

        /** The accounts, the active one and its posting defaults. */
        public val state: StateFlow<AccountsUiState> =
            combine(accounts.accounts, accounts.activeAccount, defaults) { list, active, shown ->
                AccountsUiState(
                    accounts = list,
                    activeKey = active?.key,
                    postingDefaults = shown.postingDefaults,
                    isLoadingDefaults = shown.isLoading,
                    hasDefaultsSaveFailed = shown.hasSaveFailed,
                )
            }.stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = AccountsUiState())

        init {
            viewModelScope.launch {
                accounts.activeAccount
                    .map { it?.key }
                    .distinctUntilChanged()
                    .collectLatest { key -> loadDefaults(key) }
            }
        }

        /** Makes [key] the active account. */
        public fun switchTo(key: AccountKey) {
            debug("switch requested: ${key.server.origin}")
            viewModelScope.launch { accounts.setActive(key) }
        }

        /** Signs [key] out; the account leaves the list when the sign-out is done. */
        public fun signOut(key: AccountKey) {
            debug("sign out requested: ${key.server.origin}")
            val _ = signOuts.signOut(key)
        }

        /** Saves [visibility] as the active account's default for new posts. */
        public fun setDefaultVisibility(visibility: Visibility) {
            saveDefaults { it.copy(visibility = visibility) }
        }

        /** Saves whether the active account's new posts start with their media marked sensitive. */
        public fun setDefaultSensitive(isSensitive: Boolean) {
            saveDefaults { it.copy(isSensitive = isSensitive) }
        }

        /** Reads the posting defaults of the account [key] from its server; none without an account. */
        private suspend fun loadDefaults(key: AccountKey?) {
            if (key == null) {
                defaults.value = DefaultsState()
                return
            }
            defaults.value = DefaultsState(account = key, isLoading = true)
            debug("defaults requested: ${key.server.origin}")
            val outcome = sessions.session(key)?.run { profiles.editableProfile() } ?: SIGNED_OUT
            val loaded = outcome.valueOrNull()?.toPostingDefaults()
            defaults.value = DefaultsState(account = key, postingDefaults = loaded)
            if (loaded == null) {
                val reason = (outcome as? Outcome.Failure)?.run { error::class.simpleName }
                debug("defaults unavailable: ${reason ?: "not said"}")
            } else {
                debug("defaults arrived: ${loaded.visibility}, sensitive ${loaded.isSensitive}")
            }
        }

        /** Shows the shown defaults changed by [change] at once and saves them; nothing before they load. */
        private fun saveDefaults(change: (PostingDefaults) -> PostingDefaults) {
            val shown = defaults.value
            val old = shown.postingDefaults ?: return
            val key = shown.account ?: return
            val changed = change(old)
            defaults.value = shown.copy(postingDefaults = changed, hasSaveFailed = false)
            debug("defaults save requested: ${key.server.origin}")
            viewModelScope.launch { pushDefaults(key = key, old = old, changed = changed) }
        }

        /**
         * Saves [changed] on the server of the account [key]; a failure puts [old] back and notes it, unless
         * another account's defaults are shown by then.
         */
        private suspend fun pushDefaults(
            key: AccountKey,
            old: PostingDefaults,
            changed: PostingDefaults,
        ) {
            val outcome = sessions.session(key)?.run { profiles.updatePostingDefaults(changed) } ?: SIGNED_OUT
            when (outcome) {
                is Outcome.Success -> {
                    debug("defaults saved")
                }

                is Outcome.Failure -> {
                    debug("defaults save failed: ${outcome.error::class.simpleName.orEmpty()}")
                    defaults.update { shown ->
                        if (shown.account == key) shown.copy(postingDefaults = old, hasSaveFailed = true) else shown
                    }
                }
            }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

/** The posting defaults part of the screen's state. */
private data class DefaultsState(
    /** The account these belong to, so a change or a late failure never lands on another account. */
    val account: AccountKey? = null,
    /** The defaults, or null while they load or when the server does not say. */
    val postingDefaults: PostingDefaults? = null,
    /** Whether they are still loading. */
    val isLoading: Boolean = false,
    /** Whether the last change could not be saved. */
    val hasSaveFailed: Boolean = false,
)

/** The posting defaults this profile states, or null when its server does not say who posts reach. */
internal fun EditableProfile.toPostingDefaults(): PostingDefaults? =
    defaultVisibility?.let { PostingDefaults(visibility = it, isSensitive = isSensitiveByDefault == true) }
