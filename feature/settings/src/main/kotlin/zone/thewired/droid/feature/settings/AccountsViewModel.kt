package zone.thewired.droid.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.signout.AccountSignOut
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "AccountsViewModel"

/** Lists the signed-in accounts, switches between them and signs them out. */
@HiltViewModel
public class AccountsViewModel
    @Inject
    constructor(
        /** The accounts on this phone. */
        private val accounts: AccountRepository,
        /** Signs accounts out on their servers, then forgets them. */
        private val signOuts: AccountSignOut,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) : ViewModel() {
        /** The accounts and the active one. */
        public val state: StateFlow<AccountsUiState> =
            combine(accounts.accounts, accounts.activeAccount) { list, active ->
                AccountsUiState(accounts = list, activeKey = active?.key)
            }.stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = AccountsUiState())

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

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
