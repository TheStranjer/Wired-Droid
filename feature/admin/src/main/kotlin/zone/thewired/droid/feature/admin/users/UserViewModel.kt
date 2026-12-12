package zone.thewired.droid.feature.admin.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserDetail
import zone.thewired.droid.core.protocol.admin.AdminUsersApi
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The identifier of the assisted user id argument. */
private const val USER_ID = "userId"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "UserViewModel"

/** Holds one account of an account's server and carries out what a moderator does to it. */
@HiltViewModel(assistedFactory = UserViewModel.Factory::class)
public class UserViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        /** The server's id of the account this view model holds. */
        @Assisted(USER_ID) private val userId: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for one account of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the account [userId] on the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
                @Assisted(USER_ID) userId: String,
            ): UserViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The state as it changes. */
        private val mutableState = MutableStateFlow(UserUiState())

        /** The account and what is going on with it. */
        public val state: StateFlow<UserUiState> = mutableState.asStateFlow()

        init {
            reload()
        }

        /** Loads the account again. */
        public fun reload() {
            debug("user load requested")
            mutableState.update { it.copy(isLoading = true) }
            viewModelScope.launch {
                when (val outcome = call { user(userId) }) {
                    is Outcome.Success -> {
                        val detail = outcome.value
                        debug("user arrived: ${detail.actions.size} actions, ${detail.policies.size} policies")
                        mutableState.update { it.copy(detail = detail, isLoading = false, error = null) }
                    }

                    is Outcome.Failure -> {
                        debug("user load failed: ${outcome.error}")
                        mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                    }
                }
            }
        }

        /** Does [action] to the account. */
        public fun perform(action: AdminUserAction) {
            val user = mutableState.value.detail?.user ?: return
            change(what = "action ${action.name}") { perform(user = user, action = action) }
        }

        /** Turns [policy] on or off for the account: on when it is off, off when it is on. */
        public fun togglePolicy(policy: AdminPolicy) {
            val user = mutableState.value.detail?.user ?: return
            val isOn = policy !in user.policies
            change(what = "policy ${policy.name} $isOn") { setPolicy(user = user, policy = policy, isOn = isOn) }
        }

        /** Forgets the last error. */
        public fun dismissError() {
            debug("error dismissed")
            mutableState.update { it.copy(error = null) }
        }

        /** Runs [request] on the server; [what] names it in the log. */
        private fun change(
            what: String,
            request: suspend AdminUsersApi.() -> Outcome<AdminUserDetail?>,
        ) {
            if (mutableState.value.isBusy) return
            debug("$what requested")
            mutableState.update { it.copy(isBusy = true) }
            viewModelScope.launch {
                when (val outcome = call(request)) {
                    is Outcome.Success -> {
                        show(what = what, detail = outcome.value)
                    }

                    is Outcome.Failure -> {
                        debug("$what failed: ${outcome.error}")
                        mutableState.update { it.copy(isBusy = false, error = outcome.error) }
                    }
                }
            }
        }

        /** Shows the account as [what] left it: [detail], or gone when that is null. */
        private fun show(
            what: String,
            detail: AdminUserDetail?,
        ) {
            if (detail == null) {
                debug("$what done: account gone")
                mutableState.update { it.copy(isGone = true, isBusy = false) }
            } else {
                debug("$what done: account updated")
                mutableState.update { it.copy(detail = detail, isBusy = false, error = null) }
            }
        }

        /** What [request] answers on the server's accounts; without a session the account counts as signed out. */
        private suspend fun <T> call(request: suspend AdminUsersApi.() -> Outcome<T>): Outcome<T> =
            sessionLookup.await()?.run { admin.users.request() } ?: Outcome.Failure(SessionError.Unauthorized)

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
