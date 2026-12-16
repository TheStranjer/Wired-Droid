package zone.thewired.droid.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.launch
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.push.PushTarget
import zone.thewired.droid.core.ui.emoji.EmojiChoice
import zone.thewired.droid.navigation.entries.accountsEntry
import zone.thewired.droid.navigation.entries.adminEntries
import zone.thewired.droid.navigation.entries.autoScrobbleSettingsEntry
import zone.thewired.droid.navigation.entries.bookmarksEntry
import zone.thewired.droid.navigation.entries.chatEntry
import zone.thewired.droid.navigation.entries.composeEntry
import zone.thewired.droid.navigation.entries.connectedWeightsEntry
import zone.thewired.droid.navigation.entries.directMessagesEntry
import zone.thewired.droid.navigation.entries.draftsEntry
import zone.thewired.droid.navigation.entries.editProfileEntry
import zone.thewired.droid.navigation.entries.engagementEntry
import zone.thewired.droid.navigation.entries.filterEditorEntry
import zone.thewired.droid.navigation.entries.filtersEntry
import zone.thewired.droid.navigation.entries.followListEntry
import zone.thewired.droid.navigation.entries.followRequestsEntry
import zone.thewired.droid.navigation.entries.hashtagEntry
import zone.thewired.droid.navigation.entries.homeEntry
import zone.thewired.droid.navigation.entries.imageViewEntry
import zone.thewired.droid.navigation.entries.listMembersEntry
import zone.thewired.droid.navigation.entries.listenHistoryEntry
import zone.thewired.droid.navigation.entries.listsEntry
import zone.thewired.droid.navigation.entries.mediaEntry
import zone.thewired.droid.navigation.entries.notificationsEntry
import zone.thewired.droid.navigation.entries.profileEntry
import zone.thewired.droid.navigation.entries.scrobbleEntry
import zone.thewired.droid.navigation.entries.searchEntry
import zone.thewired.droid.navigation.entries.settingsEntry
import zone.thewired.droid.navigation.entries.signInEntry
import zone.thewired.droid.navigation.entries.threadEntry
import zone.thewired.droid.place.ReadingPlaceSync
import zone.thewired.droid.push.destination
import zone.thewired.droid.shell.AccountActions
import zone.thewired.droid.shell.PlaceQuestionHost
import zone.thewired.droid.shell.ShellScaffold
import zone.thewired.droid.shell.ShellUiState
import zone.thewired.droid.signin.BrowserLauncher
import zone.thewired.droid.signin.CustomTabsBrowserLauncher

/**
 * The app's navigation (decision 8): one Navigation 3 back stack per bottom-bar tab inside the shell's chrome.
 * It starts at the active account's [Home], or at [SignIn] without one, and starts over
 * whenever the active account changes. While [ShellUiState.isLoading] it shows only the background.
 * [composeViewModelFactory], [draftsViewModelFactory], [settingsViewModelFactory],
 * [autoScrobbleSettingsViewModelFactory], [filtersViewModelFactory], [filterEditorViewModelFactory],
 * [connectedWeightsViewModelFactory], [signInViewModelFactory], [timelineViewModelFactory], [searchViewModelFactory],
 * [messagesViewModelFactory], [chatViewModelFactory], [mediaViewModelFactory],
 * [threadViewModelFactory], [notificationsViewModelFactory], [profileViewModelFactory],
 * [engagementViewModelFactory], [scrobbleViewModelFactory], [autoScrobbleOfferViewModelFactory],
 * [listenHistoryViewModelFactory], [listsViewModelFactory], [listMembersViewModelFactory] and
 * [followRequestsViewModelFactory] build those screens' view models when they are not null; Hilt does otherwise.
 * [settingsViewModelFactory] builds both the settings' view model and the accounts screen's.
 * The sign-in page opens through [browserLauncher].
 * [sharedLink] is a link another app shared, opened in the scrobble form once an account is active;
 * [onSharedLinkOpen] is told when it has been opened.
 * [onPostPublish] is told the account and the post whenever the composer published one.
 * [pushTarget] is a tapped push notification, opened as its account, which becomes active first;
 * [onPushTargetOpen] is told when it has been opened or dropped.
 * [onRefreshUnread] is called each time the account switcher opens.
 * [onEmojiUse] is told each emoji picked in an emoji picker.
 * [onWritingChange] is told whether the composer or the scrobble form is shown, so pop-ups can wait.
 * [navigationTracker] is kept told where the reader is and what they have going on.
 * [placeSync] hears where the reader is from it and its question about a place read elsewhere is shown here;
 * null asks nothing.
 */
@Composable
fun WiredDroidApp(
    state: ShellUiState,
    onSwitchAccount: (AccountKey) -> Unit,
    onSignOut: (AccountKey) -> Unit,
    modifier: Modifier = Modifier,
    onRefreshUnread: () -> Unit = {},
    onEmojiUse: (EmojiChoice) -> Unit = {},
    sharedLink: String? = null,
    onSharedLinkOpen: () -> Unit = {},
    onPostPublish: (account: String, post: Post) -> Unit = { _, _ -> },
    pushTarget: PushTarget? = null,
    onPushTargetOpen: () -> Unit = {},
    onWritingChange: (Boolean) -> Unit = {},
    navigationTracker: NavigationTracker = remember { NavigationTracker() },
    placeSync: ReadingPlaceSync? = null,
    browserLauncher: BrowserLauncher = CustomTabsBrowserLauncher(),
    composeViewModelFactory: ViewModelProvider.Factory? = null,
    draftsViewModelFactory: ViewModelProvider.Factory? = null,
    scrobbleViewModelFactory: ViewModelProvider.Factory? = null,
    settingsViewModelFactory: ViewModelProvider.Factory? = null,
    autoScrobbleSettingsViewModelFactory: ViewModelProvider.Factory? = null,
    filtersViewModelFactory: ViewModelProvider.Factory? = null,
    filterEditorViewModelFactory: ViewModelProvider.Factory? = null,
    connectedWeightsViewModelFactory: ViewModelProvider.Factory? = null,
    signInViewModelFactory: ViewModelProvider.Factory? = null,
    mediaViewModelFactory: ViewModelProvider.Factory? = null,
    timelineViewModelFactory: ViewModelProvider.Factory? = null,
    searchViewModelFactory: ViewModelProvider.Factory? = null,
    messagesViewModelFactory: ViewModelProvider.Factory? = null,
    chatViewModelFactory: ViewModelProvider.Factory? = null,
    threadViewModelFactory: ViewModelProvider.Factory? = null,
    notificationsViewModelFactory: ViewModelProvider.Factory? = null,
    profileViewModelFactory: ViewModelProvider.Factory? = null,
    engagementViewModelFactory: ViewModelProvider.Factory? = null,
    autoScrobbleOfferViewModelFactory: ViewModelProvider.Factory? = null,
    listenHistoryViewModelFactory: ViewModelProvider.Factory? = null,
    listsViewModelFactory: ViewModelProvider.Factory? = null,
    listMembersViewModelFactory: ViewModelProvider.Factory? = null,
    followRequestsViewModelFactory: ViewModelProvider.Factory? = null,
) {
    if (state.isLoading) {
        Box(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background))
    } else {
        AccountNavigation(
            state = state,
            actions =
                AccountActions(
                    onSwitchAccount = onSwitchAccount,
                    onSignOut = onSignOut,
                    onRefreshUnread = onRefreshUnread,
                    onEmojiUsed = onEmojiUse,
                ),
            dependencies =
                EntryDependencies(
                    browserLauncher = browserLauncher,
                    composeViewModelFactory = composeViewModelFactory,
                    draftsViewModelFactory = draftsViewModelFactory,
                    scrobbleViewModelFactory = scrobbleViewModelFactory,
                    autoScrobbleOfferViewModelFactory = autoScrobbleOfferViewModelFactory,
                    settingsViewModelFactory = settingsViewModelFactory,
                    autoScrobbleSettingsViewModelFactory = autoScrobbleSettingsViewModelFactory,
                    filtersViewModelFactory = filtersViewModelFactory,
                    filterEditorViewModelFactory = filterEditorViewModelFactory,
                    connectedWeightsViewModelFactory = connectedWeightsViewModelFactory,
                    signInViewModelFactory = signInViewModelFactory,
                    mediaViewModelFactory = mediaViewModelFactory,
                    timelineViewModelFactory = timelineViewModelFactory,
                    searchViewModelFactory = searchViewModelFactory,
                    messagesViewModelFactory = messagesViewModelFactory,
                    chatViewModelFactory = chatViewModelFactory,
                    threadViewModelFactory = threadViewModelFactory,
                    notificationsViewModelFactory = notificationsViewModelFactory,
                    profileViewModelFactory = profileViewModelFactory,
                    engagementViewModelFactory = engagementViewModelFactory,
                    onPostPublished = onPostPublish,
                    listenHistoryViewModelFactory = listenHistoryViewModelFactory,
                    listsViewModelFactory = listsViewModelFactory,
                    listMembersViewModelFactory = listMembersViewModelFactory,
                    followRequestsViewModelFactory = followRequestsViewModelFactory,
                    tracker = navigationTracker,
                    placeSync = placeSync,
                ),
            modifier = modifier,
            sharedLink = sharedLink,
            onSharedLinkOpen = onSharedLinkOpen,
            pushTarget = pushTarget,
            onPushTargetOpen = onPushTargetOpen,
            onWritingChange = onWritingChange,
        )
    }
}

/** The navigation of the active account, which starts over whenever that account changes. */
@Composable
private fun AccountNavigation(
    state: ShellUiState,
    actions: AccountActions,
    dependencies: EntryDependencies,
    modifier: Modifier = Modifier,
    sharedLink: String? = null,
    onSharedLinkOpen: () -> Unit = {},
    pushTarget: PushTarget? = null,
    onPushTargetOpen: () -> Unit = {},
    onWritingChange: (Boolean) -> Unit = {},
) {
    val start: NavKey = state.active?.let { Home(it.key.storageKey) } ?: SignIn
    key(start) {
        AccountLocalsProvider(state = state, onEmojiUse = actions.onEmojiUsed) {
            ShellNavigation(
                state = state,
                start = start,
                actions = actions,
                dependencies = dependencies,
                modifier = modifier,
                sharedLink = sharedLink,
                onSharedLinkOpen = onSharedLinkOpen,
                pushTarget = pushTarget,
                onPushTargetOpen = onPushTargetOpen,
                onWritingChange = onWritingChange,
            )
        }
    }
}

/**
 * The tabs' back stacks of the active account, or the sign-in back stack without one, displayed inside
 * the shell's chrome.
 */
@Composable
private fun ShellNavigation(
    state: ShellUiState,
    start: NavKey,
    actions: AccountActions,
    dependencies: EntryDependencies,
    modifier: Modifier = Modifier,
    sharedLink: String? = null,
    onSharedLinkOpen: () -> Unit = {},
    pushTarget: PushTarget? = null,
    onPushTargetOpen: () -> Unit = {},
    onWritingChange: (Boolean) -> Unit = {},
) {
    // Composable calls behind `?.let` are safe: the caller's key(start) changes exactly when the account does.
    val navigator = state.active?.let { rememberTabNavigator(it.key) } ?: rememberSignInNavigator()
    val account = state.active?.run { key.storageKey }
    SharedLinkEffect(
        link = sharedLink,
        account = account,
        navigator = navigator,
        onOpen = onSharedLinkOpen,
    )
    SignedInAgainEffect(signedOut = state.signedOut, top = navigator.shown.lastOrNull(), navigator = navigator)
    PushTargetEffect(
        target = pushTarget,
        state = state,
        actions = actions,
        navigator = navigator,
        onOpen = onPushTargetOpen,
    )
    val handle = state.active?.run { handle.toString() }
    val notices = remember { SnackbarHostState() }
    val notify = rememberNotifier(notices)
    val provider =
        entryProvider<NavKey> {
            shellEntries(
                navigator = navigator,
                dependencies = dependencies,
                account = account,
                accountHandle = handle,
                onNotice = notify,
            )
        }
    val currentKey = navigator.shown.lastOrNull() ?: start
    WritingEffect(currentKey = currentKey, onWritingChange = onWritingChange)
    NavigationTrackingEffect(navigator = navigator, tracker = dependencies.tracker)
    ShellScaffold(
        state = state,
        navigator = navigator,
        currentKey = currentKey,
        actions = actions,
        modifier = modifier,
        notices = notices,
    ) {
        NavDisplay(
            entries = rememberShownEntries(navigator = navigator, entryProvider = provider),
            onBack = navigator::back,
        )
    }
    dependencies.placeSync?.let {
        PlaceQuestionHost(sync = it, tracker = dependencies.tracker, navigator = navigator, account = account)
    }
}

/**
 * A function that shows a short confirmation on [notices]. Its scope belongs to the caller, the shell, so a
 * confirmation outlives the entry that asked for it.
 */
@Composable
private fun rememberNotifier(notices: SnackbarHostState): (String) -> Unit {
    val scope = rememberCoroutineScope()
    return { message -> scope.launch { notices.showSnackbar(message) } }
}

/**
 * Registers every destination of the shell, which move through [navigator] and are built from [dependencies].
 * [account] is the active account's storage key and [accountHandle] its handle, both null without one.
 * [onNotice] shows a short confirmation on the shell.
 */
private fun EntryProviderScope<NavKey>.shellEntries(
    navigator: Navigator,
    dependencies: EntryDependencies,
    account: String?,
    accountHandle: String?,
    onNotice: (String) -> Unit,
) {
    signInEntry(dependencies.browserLauncher, dependencies.signInViewModelFactory)
    homeEntry(navigator, dependencies.timelineViewModelFactory)
    hashtagEntry(navigator, dependencies.timelineViewModelFactory)
    listsEntry(navigator, dependencies.listsViewModelFactory, handle = accountHandle)
    listMembersEntry(navigator, dependencies.listMembersViewModelFactory)
    bookmarksEntry(navigator, dependencies.timelineViewModelFactory)
    notificationsEntry(navigator, dependencies.notificationsViewModelFactory)
    followRequestsEntry(navigator, dependencies.followRequestsViewModelFactory)
    searchEntry(navigator, dependencies.searchViewModelFactory)
    directMessagesEntry(navigator, dependencies.messagesViewModelFactory)
    chatEntry(navigator, dependencies.chatViewModelFactory, accountHandle)
    profileEntry(navigator, dependencies.profileViewModelFactory)
    listenHistoryEntry(navigator, dependencies.listenHistoryViewModelFactory)
    editProfileEntry(navigator, dependencies.profileViewModelFactory, accountHandle)
    followListEntry(navigator, dependencies.profileViewModelFactory)
    threadEntry(navigator, dependencies.threadViewModelFactory)
    engagementEntry(navigator, dependencies.engagementViewModelFactory)
    composeEntry(
        navigator = navigator,
        factory = dependencies.composeViewModelFactory,
        onPublished = dependencies.onPostPublished,
        onNotice = onNotice,
        tracker = dependencies.tracker,
    )
    draftsEntry(navigator, dependencies.draftsViewModelFactory)
    scrobbleEntry(
        navigator = navigator,
        factory = dependencies.scrobbleViewModelFactory,
        offerFactory = dependencies.autoScrobbleOfferViewModelFactory,
        accountHandle = accountHandle,
        tracker = dependencies.tracker,
    )
    settingsEntry(navigator, dependencies.settingsViewModelFactory, activeAccount = account)
    accountsEntry(navigator, dependencies.settingsViewModelFactory)
    filtersEntry(navigator, dependencies.filtersViewModelFactory, handle = accountHandle)
    filterEditorEntry(navigator, dependencies.filterEditorViewModelFactory)
    connectedWeightsEntry(navigator, dependencies.connectedWeightsViewModelFactory, handle = accountHandle)
    adminEntries(
        navigator = navigator,
        handle = accountHandle,
        browserLauncher = dependencies.browserLauncher,
        factories = dependencies.admin,
    )
    autoScrobbleSettingsEntry(dependencies.autoScrobbleSettingsViewModelFactory)
    mediaEntry(navigator, dependencies.mediaViewModelFactory, accountHandle)
    imageViewEntry(navigator, accountHandle)
}

/**
 * Opens [target] once its account is the active one in [state], switching to that account through [actions]
 * first, then reports it through [onOpen]. A target of an account that is no longer signed in is dropped.
 */
@Composable
private fun PushTargetEffect(
    target: PushTarget?,
    state: ShellUiState,
    actions: AccountActions,
    navigator: Navigator,
    onOpen: () -> Unit,
) {
    val currentOnOpen by rememberUpdatedState(onOpen)
    val active = state.active?.run { key.storageKey }
    SideEffect(key1 = target, key2 = active) {
        if (target != null) {
            val owner = state.accounts.firstOrNull { it.key.storageKey == target.account }
            when {
                owner == null -> {
                    currentOnOpen()
                }

                target.account != active -> {
                    actions.onSwitchAccount(owner.key)
                }

                else -> {
                    navigator.open(target.destination())
                    currentOnOpen()
                }
            }
        }
    }
}
