package zone.thewired.droid.shell

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import zone.thewired.droid.AccountsTestDoubles.MemoryTokenStore
import zone.thewired.droid.TestDoubles.FakeSettingsRepository
import zone.thewired.droid.core.data.AccountAuthState
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.emoji.RecentEmoji
import zone.thewired.droid.core.data.emoji.RecentEmojis
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.signout.AccountSignOut
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.session.AccountSession

/** The fakes and the builder the [ShellViewModel] tests share. */
internal object ShellViewModelDoubles {
    /** Recent emoji kept in memory, newest first. */
    class MemoryRecentEmojis : RecentEmojis {
        /** The list of each account. */
        val lists = MutableStateFlow<Map<AccountKey, List<RecentEmoji>>>(emptyMap())

        override fun observe(account: AccountKey): Flow<List<RecentEmoji>> = lists.map { it[account].orEmpty() }

        override suspend fun use(
            account: AccountKey,
            emoji: RecentEmoji,
        ) {
            lists.update { it + (account to listOf(emoji) + it[account].orEmpty()) }
        }
    }

    /** What a view model under test is built over. */
    data class Fakes(
        /** The signed-in accounts. */
        val accounts: AccountRepository,
        /** Where breadcrumbs go. */
        val log: LogSink,
        /** The session of each account that has one; read when a session is asked for. */
        val sessions: Map<AccountKey, AccountSession>,
        /** The app settings. */
        val settings: AppSettingsRepository = FakeSettingsRepository(),
        /** The recent emoji. */
        val recents: RecentEmojis = MemoryRecentEmojis(),
        /** Which accounts must sign in again. */
        val authState: AccountAuthState = AccountAuthState(log),
        /** Where published posts are announced. */
        val signals: RefreshSignals = RefreshSignals(log),
        /** The accounts whose session was looked up to load custom emoji. */
        val asked: MutableList<AccountKey> = mutableListOf(),
    )

    /** A view model over [fakes]. */
    fun TestScope.shellViewModel(fakes: Fakes): ShellViewModel {
        // Not recorded in [Fakes.asked], which counts the custom emoji's session lookups.
        val sessions = SessionProvider { key -> fakes.sessions[key] }
        val emojiSessions =
            SessionProvider { key ->
                fakes.asked += key
                fakes.sessions[key]
            }
        return ShellViewModel(
            accounts = fakes.accounts,
            settings = fakes.settings,
            loaders =
                AccountLoaders(
                    emojis = AccountEmojis(sessions = emojiSessions, log = fakes.log),
                    staffRoles = AccountStaffRoles(sessions = sessions, log = fakes.log),
                    recentEmojis = fakes.recents,
                ),
            unread =
                UnreadNotifications(
                    sessions = sessions,
                    hub = StreamHub(sessions = sessions, scope = backgroundScope),
                    log = fakes.log,
                ),
            authState = fakes.authState,
            refreshSignals = fakes.signals,
            signOuts =
                AccountSignOut(
                    accounts = fakes.accounts,
                    sessions = sessions,
                    tokens = MemoryTokenStore(),
                    registry = ProtocolRegistry(emptySet()),
                    steps = emptySet(),
                    scope = backgroundScope,
                    log = fakes.log,
                ),
        )
    }
}
