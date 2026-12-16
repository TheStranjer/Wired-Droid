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
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.emoji.RecentEmoji
import zone.thewired.droid.core.data.emoji.RecentEmojis
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.signout.AccountSignOut
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.datastore.TextScale
import zone.thewired.droid.core.datastore.textScale
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.ui.emoji.EmojiChoice
import zone.thewired.droid.navigation.NavigationTracker
import javax.inject.Inject

/** Holds what the app's chrome shows: the theme, the accounts and the active one. */
@HiltViewModel
class ShellViewModel
    @Inject
    constructor(
        private val accounts: AccountRepository,
        /** Where the app settings are kept. */
        private val settings: AppSettingsRepository,
        loaders: AccountLoaders,
        private val unread: UnreadNotifications,
        authState: AccountAuthState,
        /** Where published posts are announced. */
        private val refreshSignals: RefreshSignals,
        /** Signs accounts out. */
        private val signOuts: AccountSignOut,
    ) : ViewModel() {
        /** Where the reader is; kept here so it outlives a rotation, as the screens' own view models do. */
        val navigationTracker: NavigationTracker = NavigationTracker()

        /** The recent emoji of each account. */
        private val recents: RecentEmojis = loaders.recentEmojis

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
                .mapLatest { key -> key?.let { loaders.emojis.load(it) }.orEmpty() }
                .onStart { emit(emptyList()) }

        /**
         * The active account's staff role with the account it belongs to, loaded again when the account or its
         * capabilities change (a server check can add admin capabilities); none until then.
         */
        @OptIn(ExperimentalCoroutinesApi::class)
        private val staffRole: Flow<Pair<AccountKey?, StaffRole>> =
            accounts.activeAccount
                .distinctUntilChanged { old, new -> old?.key == new?.key && old?.capabilities == new?.capabilities }
                .mapLatest { account -> account?.let { it.key to loaders.staffRoles.load(it) } ?: NO_ROLE }
                .onStart { emit(NO_ROLE) }

        /** The active account's recent emoji; empty without an account. */
        @OptIn(ExperimentalCoroutinesApi::class)
        private val recentEmojis: Flow<List<RecentEmoji>> =
            accounts.activeAccount
                .map { it?.key }
                .distinctUntilChanged()
                .flatMapLatest { key -> key?.let { recents.observe(it) } ?: flowOf(emptyList()) }
                .onStart { emit(emptyList()) }

        /** The remote emoji the active account's server knows, loaded once per account; empty until then. */
        @OptIn(ExperimentalCoroutinesApi::class)
        private val remoteEmojis: Flow<List<CustomEmoji>> =
            accounts.activeAccount
                .map { it?.key }
                .distinctUntilChanged()
                .mapLatest { key -> key?.let { loaders.emojis.loadRemote(it) }.orEmpty() }
                .onStart { emit(emptyList()) }

        /** The active account's custom, remote and recent emoji and its staff role, as one flow. */
        private val accountExtras: Flow<AccountExtras> =
            combine(
                flow = emojis,
                flow2 = staffRole,
                flow3 = recentEmojis,
                flow4 = remoteEmojis,
            ) { loaded, role, recent, remote ->
                AccountExtras(emojis = loaded, role = role, recent = recent, remote = remote)
            }

        /** The active account's unread notifications; 0 without an account. */
        @OptIn(ExperimentalCoroutinesApi::class)
        private val unreadCount: Flow<Int> =
            accounts.activeAccount
                .map { it?.key }
                .distinctUntilChanged()
                .flatMapLatest { key -> key?.let { unread.count(it) } ?: flowOf(0) }
                .onStart { emit(0) }

        /** The active account's live unread count, with the last known count of every account. */
        private val unreadCounts: Flow<Pair<Int, Map<AccountKey, Int>>> =
            combine(unreadCount, unread.all) { active, byAccount -> active to byAccount }

        /** The chrome's state; it starts out loading until the accounts and settings are read. */
        val state: StateFlow<ShellUiState> =
            combine(
                flow = accountsAndSignedOut,
                flow2 = accounts.activeAccount,
                flow3 = settings.settings,
                flow4 = accountExtras,
                flow5 = unreadCounts,
                transform = { (list, signedOut), active, current, extras, (unseen, byAccount) ->
                    // A role still held for the account switched away from never counts for the new one.
                    val (roleOwner, ownedRole) = extras.role
                    ShellUiState(
                        themeName = themeNamed(current.themeId),
                        accounts = list,
                        active = active,
                        isLoading = false,
                        customEmojis = extras.emojis,
                        recentEmojis = extras.recent,
                        remoteEmojis = extras.remote,
                        unreadNotifications = unseen,
                        signedOut = signedOut,
                        unreadByAccount = byAccount,
                        textScale = current.textScale,
                        staffRole = ownedRole.takeIf { roleOwner == active?.key } ?: StaffRole.NONE,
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

        /** Stores [scale], snapped to a step and kept in range, as the app's own text size. */
        fun setTextScale(scale: Float) {
            viewModelScope.launch { settings.update { it.copy(textScalePercent = TextScale.percentOf(scale)) } }
        }

        /**
         * Asks the servers of the accounts other than the active one for their unread counts, so the account switcher
         * shows fresh numbers; the active account's count is already followed live.
         */
        fun refreshUnread() {
            val current = state.value
            val others = current.accounts.map { it.key }.filterNot { it == current.active?.key }
            viewModelScope.launch { unread.refreshEach(others) }
        }

        /** Remembers that the active account picked [choice]. */
        fun useEmoji(choice: EmojiChoice) {
            val active = state.value.active ?: return
            viewModelScope.launch { recents.use(active.key, RecentEmoji(emoji = choice.emoji, url = choice.url)) }
        }

        /** Signs [key] out: its push subscription and token are ended on the server, then the account is forgotten. */
        fun signOut(key: AccountKey) {
            val _ = signOuts.signOut(key)
        }

        /** Announces that the account whose `storageKey` is [account] published [post], so open screens can show it. */
        fun onPostPublished(
            account: String,
            post: Post,
        ) {
            val key = AccountKey.parse(account) ?: return
            refreshSignals.emit(RefreshSignal.PostPublished(account = key, post = post))
        }

        private companion object {
            /** How long the state stays hot after the last collector leaves, so a rotation does not reload it. */
            const val STOP_TIMEOUT_MILLIS = 5_000L

            /** The staff role before any account's is loaded, and without an account: nobody's, and none. */
            val NO_ROLE: Pair<AccountKey?, StaffRole> = null to StaffRole.NONE

            /** The theme whose lowercase name is [id]; the default theme when there is none. */
            fun themeNamed(id: String): ThemeName =
                ThemeName.entries.firstOrNull { it.name.lowercase() == id } ?: ThemeName.Wired
        }
    }
