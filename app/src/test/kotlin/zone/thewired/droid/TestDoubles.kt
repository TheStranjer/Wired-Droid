package zone.thewired.droid

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.signin.BeginResult
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.datastore.DraftStore
import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.logging.LogBuffer
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.ScheduledPost
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.push.PushStatus
import zone.thewired.droid.core.push.PushSwitch
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.trackinfo.TrackLookupChain
import zone.thewired.droid.feature.compose.ComposeDependencies
import zone.thewired.droid.feature.compose.ComposeStart
import zone.thewired.droid.feature.compose.ComposeViewModel
import zone.thewired.droid.feature.compose.DraftsViewModel
import zone.thewired.droid.feature.compose.MediaReader
import zone.thewired.droid.feature.dms.ChatViewModel
import zone.thewired.droid.feature.dms.MessagesViewModel
import zone.thewired.droid.feature.media.MediaViewModel
import zone.thewired.droid.feature.notifications.NotificationsViewModel
import zone.thewired.droid.feature.profile.EditProfileViewModel
import zone.thewired.droid.feature.profile.ImageReader
import zone.thewired.droid.feature.profile.ProfileViewModel
import zone.thewired.droid.feature.scrobble.ScrobbleViewModel
import zone.thewired.droid.feature.search.SearchViewModel
import zone.thewired.droid.feature.settings.DeviceInfo
import zone.thewired.droid.feature.settings.SettingsViewModel
import zone.thewired.droid.feature.signin.SignInStarter
import zone.thewired.droid.feature.signin.SignInViewModel
import zone.thewired.droid.feature.thread.EngagementViewModel
import zone.thewired.droid.feature.thread.ThreadViewModel
import zone.thewired.droid.feature.timeline.TimelineSources
import zone.thewired.droid.feature.timeline.TimelineViewModel
import zone.thewired.droid.shell.ShellUiState
import kotlin.time.Clock
import kotlin.time.Instant

/** Shared fakes and sample values of this module's tests. */
internal object TestDoubles {
    /** When the sample notification happened, in seconds since 1970. */
    private const val NOTIFICATION_SECONDS = 1_700_000_000L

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

    /**
     * A factory of a settings view model over in-memory stores, for tests that open the Settings destination.
     * It also builds the view model of the accounts screen, which lists the same [accounts].
     */
    fun settingsViewModelFactory(accounts: List<StoredAccount> = emptyList()): ViewModelProvider.Factory {
        val repository = FakeAccountRepository(accounts)
        val viewModel =
            SettingsViewModel(
                repository = FakeSettingsRepository(),
                logBuffer = LogBuffer(capacity = 10, clock = Clock.System),
                accounts = repository,
                deviceInfo = DeviceInfo(appVersion = "0.1.0", androidVersion = "15", device = "Test Phone"),
                push = FakePushSwitch(),
            )
        return viewModelFactory {
            initializer { viewModel }
            initializer { AccountsTestDoubles.accountsViewModel(repository) }
        }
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

    /**
     * A factory of a timeline view model of the first test account that serves [posts] as the timeline [kind]
     * and calls [onLoad] each time a page of it is asked for.
     */
    fun timelineViewModelFactory(
        kind: TimelineKind = TimelineKind.Home,
        posts: List<Post> = listOf(timelinePost()),
        onLoad: () -> Unit = {},
    ): ViewModelProvider.Factory {
        val owner = account("1").key
        val session = FakeAccountSession(account = owner)
        session.timelines.timeline = { _, _ ->
            onLoad()
            Outcome.Success(Page(items = posts, next = null, previous = null))
        }
        val viewModel =
            TimelineViewModel(
                account = owner.storageKey,
                initialKind = kind,
                sessions = SessionProvider { session },
                sources =
                    TimelineSources(
                        hub = hubOf(session),
                        cache = TimelineTestDoubles.PassThroughTimelineCache(),
                        anchors = TimelineTestDoubles.RecordingTimelineAnchors(),
                    ),
                store = storeOf(session),
                signals = RefreshSignals(LogSink { _, _, _ -> }),
                log = LogSink { _, _, _ -> },
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** A hub over [session] whose live updates never come, as the sample sessions have none. */
    private fun hubOf(session: FakeAccountSession): StreamHub =
        StreamHub(sessions = SessionProvider { session }, scope = CoroutineScope(SupervisorJob()))

    /** A post store over [session] whose requests run on their own threads, as a screen's would. */
    private fun storeOf(session: FakeAccountSession): PostStore =
        PostStore(
            sessions = SessionProvider { session },
            scope = CoroutineScope(SupervisorJob()),
            log = LogSink { _, _, _ -> },
        )

    /** The other account of the sample conversation and chat, without an avatar. */
    private fun friend(): Author =
        SampleData.author("2").copy(displayName = "Friend", avatarUrl = null, emojis = emptyList())

    /** A message with the text "Hello chat" that the friend sent in the chat `c1`. */
    private fun chatMessage(): ChatMessage =
        ChatMessage(
            id = "m1",
            chatId = "c1",
            authorId = friend().id,
            content = "<p>Hello chat</p>",
            createdAt = Instant.fromEpochSeconds(1_700_000_000L),
            attachment = null,
            emojis = emptyList(),
            isUnread = false,
        )

    /**
     * A factory of a messages view model of the first test account whose server has chats when [hasChats]
     * is true; it serves one conversation with the text "Hello direct" and one chat with the text "Hello chat".
     */
    fun messagesViewModelFactory(hasChats: Boolean = false): ViewModelProvider.Factory {
        val owner = account("1").key
        val features = if (hasChats) setOf(Capability.ChatMessages) else emptySet()
        val session = FakeAccountSession(account = owner, capabilities = Capabilities(features))
        val post = timelinePost().copy(id = "p1", content = "<p>Hello direct</p>", author = friend())
        val conversation =
            ConversationSummary(id = "d1", participants = listOf(friend()), lastPost = post, isUnread = true)
        val chat =
            Chat(
                id = "c1",
                participant = friend(),
                lastMessage = chatMessage(),
                unreadCount = 2,
                updatedAt = Instant.fromEpochSeconds(1_700_000_000L),
            )
        session.directMessages.conversations =
            { Outcome.Success(Page(listOf(conversation), next = null, previous = null)) }
        session.directMessages.chats = { Outcome.Success(Page(listOf(chat), next = null, previous = null)) }
        val viewModel =
            MessagesViewModel(
                account = owner.storageKey,
                sessions = SessionProvider { session },
                hub = hubOf(session),
                log = LogSink { _, _, _ -> },
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** A factory of a chat view model of the chat `c1` of the first test account, with the message "Hello chat". */
    fun chatViewModelFactory(): ViewModelProvider.Factory {
        val owner = account("1").key
        val session = FakeAccountSession(account = owner, capabilities = Capabilities(setOf(Capability.ChatMessages)))
        session.directMessages.chatMessages = { _, _ ->
            Outcome.Success(Page(listOf(chatMessage()), next = null, previous = null))
        }
        val viewModel =
            ChatViewModel(
                account = owner.storageKey,
                chatId = "c1",
                sessions = SessionProvider { session },
                hub = hubOf(session),
                savedState = SavedStateHandle(),
                log = LogSink { _, _, _ -> },
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** A factory of a media view model of the first test account whose post has one file the viewer cannot show. */
    fun mediaViewModelFactory(): ViewModelProvider.Factory {
        val owner = account("1").key
        val session = FakeAccountSession(account = owner)
        val attachment =
            SampleData
                .post()
                .media
                .first()
                .copy(type = MediaType.Unknown)
        val post = SampleData.post().copy(media = listOf(attachment))
        session.timelines.post = { Outcome.Success(post) }
        val viewModel =
            MediaViewModel(
                account = owner.storageKey,
                postId = post.id,
                initialIndex = 0,
                sessions = SessionProvider { session },
                log = LogBuffer(capacity = 10, clock = Clock.System),
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /**
     * A factory of a thread view model of the first test account whose thread has one ancestor, the
     * focus and one reply, written as "Hello ancestor", "Hello focus" and "Hello reply".
     */
    fun threadViewModelFactory(): ViewModelProvider.Factory {
        val owner = account("1").key
        val session = FakeAccountSession(account = owner)
        val thread =
            PostThread(
                ancestors = listOf(threadPost(id = "10", text = "Hello ancestor")),
                focus = threadPost(id = "11", text = "Hello focus"),
                descendants = listOf(threadPost(id = "12", text = "Hello reply")),
            )
        session.timelines.thread = { Outcome.Success(thread) }
        val viewModel =
            ThreadViewModel(
                account = owner.storageKey,
                postId = "11",
                sessions = SessionProvider { session },
                store = storeOf(session),
                signals = RefreshSignals(LogSink { _, _, _ -> }),
                log = LogSink { _, _, _ -> },
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** A plain post with the server id [id] and the text [text]. */
    private fun threadPost(
        id: String,
        text: String,
    ): Post = timelinePost().copy(id = id, content = "<p>$text</p>")

    /** A factory of an engagement view model of the first test account whose post "11" "Ada" favourited. */
    fun engagementViewModelFactory(): ViewModelProvider.Factory {
        val owner = account("1").key
        val session = FakeAccountSession(account = owner)
        val ada = SampleData.author("2").copy(displayName = "Ada", avatarUrl = null, emojis = emptyList())
        session.interactions.favouritedBy = { _, _ ->
            Outcome.Success(Page(items = listOf(ada), next = null, previous = null))
        }
        val viewModel =
            EngagementViewModel(
                account = owner.storageKey,
                postId = "11",
                kind = EngagementKind.Favourites,
                sessions = SessionProvider { session },
                log = LogSink { _, _, _ -> },
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** A factory of a search view model of the first test account whose every search finds nothing. */
    fun searchViewModelFactory(): ViewModelProvider.Factory {
        val owner = account("1").key
        val session = FakeAccountSession(account = owner)
        val nothing = SearchResults(accounts = emptyList(), posts = emptyList(), hashtags = emptyList())
        session.search.search = { Outcome.Success(nothing) }
        val viewModel =
            SearchViewModel(
                account = owner.storageKey,
                sessions = SessionProvider { session },
                store = storeOf(session),
                log = LogSink { _, _, _ -> },
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /**
     * A factory of a composer view model of the first test account whose sends are answered with [sent],
     * for tests that open the Compose destination; it quotes the post [quoteId], which its thread serves.
     */
    fun composeViewModelFactory(
        sent: Outcome<Post> = Outcome.Success(timelinePost()),
        quoteId: String? = null,
    ): ViewModelProvider.Factory {
        val owner = account("1")
        val session = FakeAccountSession(account = owner.key)
        session.publishing.publish = { sent }
        session.publishing.schedule = { _, at -> Outcome.Success(ScheduledPost(id = "s1", at = at)) }
        val quoted = threadPost(id = "q1", text = "Hello quoted")
        session.timelines.thread = {
            Outcome.Success(PostThread(ancestors = emptyList(), focus = quoted, descendants = emptyList()))
        }
        val viewModel =
            ComposeViewModel(
                account = owner.key.storageKey,
                start = ComposeStart(quoteId = quoteId),
                dependencies =
                    ComposeDependencies(
                        sessions = SessionProvider { session },
                        accounts = FakeAccountRepository(listOf(owner)),
                        reader = MediaReader { null },
                        drafts = ListedDraftStore(),
                        clock = Clock.System,
                        log = LogSink { _, _, _ -> },
                        posts = storeOf(session),
                    ),
                savedState = SavedStateHandle(),
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** A factory of a drafts view model of the first test account that lists [drafts]. */
    fun draftsViewModelFactory(drafts: List<StoredDraft> = emptyList()): ViewModelProvider.Factory {
        val owner = account("1")
        val viewModel =
            DraftsViewModel(
                account = owner.key.storageKey,
                drafts = ListedDraftStore(drafts),
                accounts = FakeAccountRepository(listOf(owner)),
                log = LogSink { _, _, _ -> },
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** A draft store that lists [initial] until each is deleted; it saves nothing and restores nothing. */
    private class ListedDraftStore(
        initial: List<StoredDraft> = emptyList(),
    ) : DraftStore {
        private val kept = MutableStateFlow(initial)

        override fun drafts(account: String): Flow<List<StoredDraft>> = kept

        override suspend fun draft(
            account: String,
            context: String,
        ): StoredDraft? = null

        override suspend fun save(
            account: String,
            draft: StoredDraft,
        ) = Unit

        override suspend fun delete(
            account: String,
            context: String,
        ) {
            kept.update { list -> list.filterNot { it.context == context } }
        }
    }

    /** A factory of a scrobble view model of the first test account, whose server keeps listens. */
    fun scrobbleViewModelFactory(): ViewModelProvider.Factory {
        val owner = account("1").copy(capabilities = Capabilities(setOf(Capability.Scrobbles)))
        val session = FakeAccountSession(account = owner.key, capabilities = owner.capabilities)
        val viewModel =
            ScrobbleViewModel(
                account = owner.key.storageKey,
                link = null,
                sessions = SessionProvider { session },
                accounts = FakeAccountRepository(listOf(owner)),
                lookups = TrackLookupChain(lookups = emptySet(), log = LogSink { _, _, _ -> }),
                log = LogSink { _, _, _ -> },
            )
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
     * the profile has one post, "Hello profile". It also builds the profile editor's view model.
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
            ProfileViewModel(
                account = owner.storageKey,
                accountId = accountId,
                sessions = SessionProvider { session },
                store = storeOf(session),
                log = LogSink { _, _, _ -> },
            )
        session.profiles.editableProfile = { Outcome.Success(EditableProfile("Lain", "About me", emptyList())) }
        val editViewModel =
            EditProfileViewModel(
                account = owner.storageKey,
                sessions = SessionProvider { session },
                reader = ImageReader { null },
                log = LogSink { _, _, _ -> },
            )
        return viewModelFactory {
            initializer { viewModel }
            initializer { editViewModel }
        }
    }

    /** A follow notification: "Lain followed you", from an account without an avatar. */
    fun followNotification(): Notification =
        Notification(
            id = "n1",
            type = NotificationType.Follow,
            createdAt = Instant.fromEpochSeconds(NOTIFICATION_SECONDS),
            account = SampleData.author("2").copy(displayName = "Lain", avatarUrl = null, emojis = emptyList()),
            post = null,
            reaction = null,
        )

    /** A factory of a notifications view model of the first test account that serves [notifications]. */
    fun notificationsViewModelFactory(
        notifications: List<Notification> = listOf(followNotification()),
    ): ViewModelProvider.Factory {
        val owner = account("1").key
        val session = FakeAccountSession(account = owner)
        val page = Outcome.Success(Page(items = notifications, next = null, previous = null))
        session.notifications.notifications = { page }
        val sessions = SessionProvider { session }
        val hub = hubOf(session)
        val log = LogSink { _, _, _ -> }
        val viewModel =
            NotificationsViewModel(
                account = owner.storageKey,
                sessions = sessions,
                hub = hub,
                unread = UnreadNotifications(sessions = sessions, hub = hub, log = log),
                store = storeOf(session),
                signals = RefreshSignals(log),
                log = log,
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** A factory of a sign-in view model whose starter always answers [result], for tests that open SignIn. */
    fun signInViewModelFactory(
        result: BeginResult = BeginResult.Unsupported(reasons = emptyList()),
    ): ViewModelProvider.Factory {
        val viewModel =
            SignInViewModel(
                starter = SignInStarter { result },
                log = LogSink { _, _, _ -> },
                savedState = SavedStateHandle(),
            )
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

    /** A push switch that only moves its status between off and on. */
    class FakePushSwitch : PushSwitch {
        override val status = MutableStateFlow<PushStatus>(PushStatus.Off)

        override suspend fun enable() {
            status.value = PushStatus.On
        }

        override suspend fun disable() {
            status.value = PushStatus.Off
        }
    }
}
