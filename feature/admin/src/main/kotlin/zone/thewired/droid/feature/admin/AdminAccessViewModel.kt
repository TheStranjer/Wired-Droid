package zone.thewired.droid.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.signin.BeginResult
import zone.thewired.droid.core.data.signin.SignInCoordinator
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.signin.AdminAccess
import javax.inject.Inject

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "AdminAccessViewModel"

/** How long the state keeps following the account after the screen stops collecting it. */
private const val STOP_TIMEOUT_MILLIS = 5_000L

/**
 * Tells the admin home whether the active account's token lacks the admin scopes, and starts the admin sign-in
 * that asks for them.
 */
@HiltViewModel
public class AdminAccessViewModel
    @Inject
    constructor(
        /** Tells which account is active and what its token was granted. */
        private val accounts: AccountRepository,
        /** Starts the admin sign-in. */
        private val coordinator: SignInCoordinator,
        /** Where the breadcrumbs of each step go. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Where [grant] queues the address to open until the screen collects it. */
        private val urlChannel = Channel<String>(Channel.BUFFERED)

        /** How the latest start is going; its `isGrantNeeded` is not used. */
        private val progress = MutableStateFlow(AdminAccessUiState())

        /** Whether the active account's token was refused the admin scopes. */
        private val grantNeeded =
            accounts.activeAccount
                .distinctUntilChangedBy { it?.key to it?.adminAccess }
                .onEach { debug("admin access: ${it?.run { adminAccess.name } ?: "no account"}") }
                .map { it?.adminAccess == AdminAccess.NotGranted }

        /** What the admin home shows about admin access. */
        public val state: StateFlow<AdminAccessUiState> =
            combine(progress, grantNeeded) { current, isNeeded -> current.copy(isGrantNeeded = isNeeded) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = AdminAccessUiState(),
                )

        /** The addresses the screen should open in the browser; each arrives once. */
        public val browserUrls: Flow<String> = urlChannel.receiveAsFlow()

        /** Starts the admin sign-in of the active account, unless one is already starting. */
        public fun grant() {
            if (progress.value.isStarting) return
            progress.value = AdminAccessUiState(isStarting = true)
            debug("admin sign-in requested")
            viewModelScope.launch { start() }
        }

        /** Asks the coordinator for the active account's admin sign-in and passes on how that went. */
        private suspend fun start() {
            val account = accounts.activeAccount.first()
            if (account == null) {
                progress.value = AdminAccessUiState()
            } else {
                finish(coordinator.beginAdmin(account))
            }
        }

        /** Sends the address to open when the sign-in began, or says why it did not. */
        private suspend fun finish(result: BeginResult) {
            if (result is BeginResult.OpenBrowser) {
                debug("admin sign-in started: browser")
                urlChannel.send(result.url)
                progress.value = AdminAccessUiState()
            } else {
                // An admin sign-in detects nothing, so any result but a failure is one this screen cannot explain.
                val error = (result as? BeginResult.Failed)?.error ?: SessionError.Unsupported(null)
                debug("admin sign-in failed: $error")
                progress.value = AdminAccessUiState(error = error)
            }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
