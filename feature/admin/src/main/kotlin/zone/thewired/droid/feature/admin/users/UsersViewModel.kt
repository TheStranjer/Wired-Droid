package zone.thewired.droid.feature.admin.users

import androidx.compose.foundation.text.input.TextFieldState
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
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserOrigin
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.protocol.admin.AdminUserRole
import zone.thewired.droid.core.protocol.admin.AdminUserStatus
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "UsersViewModel"

/**
 * Holds the accounts of an account's server, a page at a time, narrowed by a search and three filters; built with
 * the account's `storageKey`.
 */
@HiltViewModel(assistedFactory = UsersViewModel.Factory::class)
public class UsersViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for the accounts of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the accounts of the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
            ): UsersViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The search being typed; applied by [search]. */
        public val searchText: TextFieldState = TextFieldState()

        /** The query as it is picked. */
        private val mutableQuery = MutableStateFlow(AdminUserQuery())

        /** The query the list shows. */
        public val query: StateFlow<AdminUserQuery> = mutableQuery.asStateFlow()

        /** The accounts matching [query], page by page. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val users: Flow<PagingData<AdminUser>> =
            mutableQuery
                .flatMapLatest { current -> sessionPager { cursor -> load(query = current, cursor = cursor) }.flow }
                .cachedIn(viewModelScope)

        /** Lists the accounts matching the typed search. */
        public fun search() {
            debug("search applied")
            mutableQuery.update { it.copy(text = searchText.text.toString().trim()) }
        }

        /** Lists accounts from [origin]. */
        public fun selectOrigin(origin: AdminUserOrigin) {
            debug("origin selected: ${origin.name}")
            mutableQuery.update { it.copy(origin = origin) }
        }

        /** Lists accounts in [status]. */
        public fun selectStatus(status: AdminUserStatus) {
            debug("status selected: ${status.name}")
            mutableQuery.update { it.copy(status = status) }
        }

        /** Lists accounts with [role]. */
        public fun selectRole(role: AdminUserRole) {
            debug("role selected: ${role.name}")
            mutableQuery.update { it.copy(role = role) }
        }

        /** One page of accounts matching [query] from [cursor]; without a session the account counts as signed out. */
        private suspend fun load(
            query: AdminUserQuery,
            cursor: Cursor?,
        ): Outcome<Page<AdminUser>> {
            val filters = "${query.origin.name}/${query.status.name}/${query.role.name}"
            debug("users page requested: $filters, ${cursor?.value ?: "start"}")
            val outcome =
                sessionLookup.await()?.run { admin.users.users(query = query, cursor = cursor) }
                    ?: Outcome.Failure(SessionError.Unauthorized)
            debug(describe(outcome))
            return outcome
        }

        /** The shape of a page's [outcome] for the log, without who is on it. */
        private fun describe(outcome: Outcome<Page<AdminUser>>): String =
            when (outcome) {
                is Outcome.Success -> {
                    val next = if (outcome.value.next == null) "absent" else "present"
                    "users page arrived: ${outcome.value.items.size}, next $next"
                }

                is Outcome.Failure -> {
                    "users page failed: ${outcome.error}"
                }
            }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
