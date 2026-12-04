package zone.thewired.droid.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountAuthState
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import javax.inject.Inject

/** Holds what the app's chrome shows: the theme, the accounts and the active one. */
@HiltViewModel
class ShellViewModel
    @Inject
    constructor(
        private val accounts: AccountRepository,
        settings: AppSettingsRepository,
        private val sessions: SessionProvider,
        private val log: LogSink,
        private val unread: UnreadNotifications,
        authState: AccountAuthState,
        /** Where published posts are announced. */
        private val refreshSignals: RefreshSignals,
    ) : ViewModel() {
        /** The accounts, with the one that must sign in again (the active one first), or null. */
        private val accountsAndSignedOut: Flow<Pair<List<StoredAccount>, StoredAccount?>> =
            combine(
                flow = accounts.accounts,
                flow2 = accounts.activeAccount,
                flow3 = authState.needsSignIn,
            ) { list, active, flagged ->
                list to (active?.takeIf { it.key in flagged } ?: list.firstOrNull { it.key in flagged })
            }

        /** The active account's custom emoji, loaded once per account; empty until then. */
        @OptIn(ExperimentalCoroutinesApi::class)
        private val emojis: Flow<List<CustomEmoji>> =
            accounts.activeAccount
                .map { it?.key }
                .distinctUntilChanged()
                .mapLatest { key -> key?.let { loadEmojis(it) }.orEmpty() }
                .onStart { emit(emptyList()) }

        /** The active account's unread notifications; 0 without an account. */
        @OptIn(ExperimentalCoroutinesApi::class)
        private val unreadCount: Flow<Int> =
            accounts.activeAccount
                .map { it?.key }
                .distinctUntilChanged()
                .flatMapLatest { key -> key?.let { unreadOf(it) } ?: flowOf(0) }
                .onStart { emit(0) }

        /** The chrome's state; it starts out loading until the accounts and settings are read. */
        val state: StateFlow<ShellUiState> =
            combine(
                flow = accountsAndSignedOut,
                flow2 = accounts.activeAccount,
                flow3 = settings.settings,
                flow4 = emojis,
                flow5 = unreadCount,
                transform = { (list, signedOut), active, current, loaded, unseen ->
                    ShellUiState(
                        themeName = themeNamed(current.themeId),
                        accounts = list,
                        active = active,
                        isLoading = false,
                        customEmojis = loaded,
                        unreadNotifications = unseen,
                        signedOut = signedOut,
                    )
                },
            ).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
                initialValue =
                    ShellUiState(
                        themeName = ThemeName.Wired,
                        accounts = emptyList(),
                        active = null,
                        isLoading = true,
                    ),
            )

        /** Makes [key] the active account. */
        fun switchTo(key: AccountKey) {
            viewModelScope.launch { accounts.setActive(key) }
        }

        /** Signs [key] out: its token and the account are removed. */
        fun signOut(key: AccountKey) {
            viewModelScope.launch { accounts.remove(key) }
        }

        /** Announces that the account whose `storageKey` is [account] published [post], so open screens can show it. */
        fun onPostPublished(
            account: String,
            post: Post,
        ) {
            val key = AccountKey.parse(account) ?: return
            refreshSignals.emit(RefreshSignal.PostPublished(account = key, post = post))
        }

        /**
         * The live unread notification count of [key]. A function, because inside an initializer `unread`
         * names the constructor parameter, which leaves the property unused.
         */
        private fun unreadOf(key: AccountKey): Flow<Int> = unread.count(key)

        /** The custom emoji of [key]'s server, or an empty list when there is no session or the call fails. */
        private suspend fun loadEmojis(key: AccountKey): List<CustomEmoji> {
            val session = sessions.session(key)
            if (session == null) {
                breadcrumb("emoji load failed: no session for ${key.server.origin}")
                return emptyList()
            }
            return when (val outcome = session.emojis.customEmojis()) {
                is Outcome.Success -> {
                    breadcrumb("emoji load: ${outcome.value.size} for ${key.server.origin}")
                    outcome.value
                }

                is Outcome.Failure -> {
                    breadcrumb("emoji load failed: ${outcome.error}")
                    emptyList()
                }
            }
        }

        /** Writes one step to the log. */
        private fun breadcrumb(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }

        private companion object {
            /** The tag of this view model's log entries. */
            const val LOG_TAG = "ShellViewModel"

            /** How long the state stays hot after the last collector leaves, so a rotation does not reload it. */
            const val STOP_TIMEOUT_MILLIS = 5_000L

            /** The theme whose lowercase name is [id]; the default theme when there is none. */
            fun themeNamed(id: String): ThemeName =
                ThemeName.entries.firstOrNull { it.name.lowercase() == id } ?: ThemeName.Wired
        }
    }
