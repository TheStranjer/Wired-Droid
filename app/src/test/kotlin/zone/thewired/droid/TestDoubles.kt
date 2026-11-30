package zone.thewired.droid

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.signin.BeginResult
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.logging.LogBuffer
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.profile.ProfileViewModel
import zone.thewired.droid.feature.settings.DeviceInfo
import zone.thewired.droid.feature.settings.SettingsViewModel
import zone.thewired.droid.feature.signin.SignInStarter
import zone.thewired.droid.feature.signin.SignInViewModel
import zone.thewired.droid.feature.timeline.TimelineViewModel
import zone.thewired.droid.shell.ShellUiState
import kotlin.time.Clock

/** Shared fakes and sample values of this module's tests. */
internal object TestDoubles {
    /** An account on `example.social` with the server id [id]. */
    fun account(id: String = "1"): StoredAccount =
        StoredAccount(
            key = AccountKey(ProtocolId("proto"), ServerAddress("example.social"), id),
            handle = Handle("user$id", "example.social"),
            displayName = "User $id",
            avatarUrl = null,
            capabilities = Capabilities.NONE,
            limits = ServerLimits.DEFAULT,
        )

    /** A loaded shell state for [accounts], with the first one active unless [active] says otherwise. */
    fun shellState(
        accounts: List<StoredAccount>,
        active: StoredAccount? = accounts.firstOrNull(),
        themeName: ThemeName = ThemeName.Wired,
    ): ShellUiState = ShellUiState(themeName = themeName, accounts = accounts, active = active, isLoading = false)

    /** A factory of a settings view model over in-memory stores, for tests that open the Settings destination. */
    fun settingsViewModelFactory(): ViewModelProvider.Factory {
        val viewModel =
            SettingsViewModel(
                repository = FakeSettingsRepository(),
                logBuffer = LogBuffer(capacity = 10, clock = Clock.System),
                accounts = FakeAccountRepository(),
                deviceInfo = DeviceInfo(appVersion = "0.1.0", androidVersion = "15", device = "Test Phone"),
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** A plain post whose text is "Hello timeline", without avatar, media, poll or content warning. */
    fun timelinePost(): Post =
        SampleData.post().let { sample ->
            sample.copy(
                author = sample.author.copy(avatarUrl = null),
                content = "<p>Hello timeline</p>",
                spoilerText = "",
                media = emptyList(),
                poll = null,
            )
        }

    /** A factory of a timeline view model of the first test account that serves [posts] as the timeline [kind]. */
    fun timelineViewModelFactory(
        kind: TimelineKind = TimelineKind.Home,
        posts: List<Post> = listOf(timelinePost()),
    ): ViewModelProvider.Factory {
        val owner = account("1").key
        val session = FakeAccountSession(account = owner)
        session.timelines.timeline = { _, _ -> Outcome.Success(Page(items = posts, next = null, previous = null)) }
        val viewModel =
            TimelineViewModel(account = owner.storageKey, initialKind = kind, sessions = SessionProvider { session })
        return viewModelFactory { initializer { viewModel } }
    }

    /** The profile of the account [accountId]: a bio that says "About me", no header image, avatar or fields. */
    fun profile(accountId: String): Profile =
        Profile(
            author =
                Author(
                    id = accountId,
                    handle = Handle("user$accountId", "example.social"),
                    displayName = "Profile $accountId",
                    avatarUrl = null,
                    emojis = emptyList(),
                    isBot = false,
                    isLocked = false,
                ),
            note = "<p>About me</p>",
            headerUrl = null,
            url = null,
            fields = emptyList(),
            followersCount = 3,
            followingCount = 2,
            postsCount = 1,
            createdAt = null,
        )

    /**
     * A factory of a profile view model of the first test account looking at the account [accountId];
     * the profile has one post, "Hello profile".
     */
    fun profileViewModelFactory(accountId: String = "1"): ViewModelProvider.Factory {
        val owner = account("1").key
        val session = FakeAccountSession(account = owner)
        val post = timelinePost().copy(content = "<p>Hello profile</p>")
        session.profiles.profile = { id -> Outcome.Success(profile(id)) }
        session.profiles.relationship = { id ->
            Outcome.Success(
                Relationship(
                    accountId = id,
                    isFollowing = false,
                    isFollowedBy = false,
                    isRequested = false,
                    isBlocking = false,
                    isMuting = false,
                ),
            )
        }
        session.profiles.posts = { _, _ -> Outcome.Success(Page(items = listOf(post), next = null, previous = null)) }
        val viewModel =
            ProfileViewModel(account = owner.storageKey, accountId = accountId, sessions = SessionProvider { session })
        return viewModelFactory { initializer { viewModel } }
    }

    /** A factory of a sign-in view model whose starter always answers [result], for tests that open SignIn. */
    fun signInViewModelFactory(
        result: BeginResult = BeginResult.Unsupported(reasons = emptyList()),
    ): ViewModelProvider.Factory {
        val viewModel = SignInViewModel(starter = SignInStarter { result })
        return viewModelFactory { initializer { viewModel } }
    }

    /** An account repository held in memory that records which accounts were activated and removed. */
    class FakeAccountRepository(
        initial: List<StoredAccount> = emptyList(),
    ) : AccountRepository {
        override val accounts = MutableStateFlow(initial)
        override val activeAccount = MutableStateFlow(initial.firstOrNull())
        val activated = mutableListOf<AccountKey>()
        val removed = mutableListOf<AccountKey>()

        override suspend fun add(
            account: StoredAccount,
            token: String,
        ) {
            accounts.value = accounts.value + account
        }

        override suspend fun remove(key: AccountKey) {
            removed += key
        }

        override suspend fun setActive(key: AccountKey) {
            activated += key
        }
    }

    /** An app settings repository held in memory. */
    class FakeSettingsRepository(
        initial: AppSettings = AppSettings(),
    ) : AppSettingsRepository {
        val current = MutableStateFlow(initial)
        override val settings = current

        override suspend fun update(transform: (AppSettings) -> AppSettings) {
            current.value = transform(current.value)
        }
    }
}
