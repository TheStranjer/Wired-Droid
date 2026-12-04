package zone.thewired.droid.shell

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.designsystem.component.Avatar
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.navigation.Chat
import zone.thewired.droid.navigation.Compose
import zone.thewired.droid.navigation.EditProfile
import zone.thewired.droid.navigation.Media
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Scrobble
import zone.thewired.droid.navigation.SignIn
import zone.thewired.droid.navigation.SignInAgain
import zone.thewired.droid.navigation.Tab

/** The size of the active account's avatar in the top bar. */
private val TOP_BAR_AVATAR = 24.dp

/** The side of a tab's icon. */
private val TAB_ICON_SIZE = 24.dp

/** The height every touch target has at least. */
private val TARGET_HEIGHT = 48.dp

/** The largest unread count a badge spells out; above it the badge says there are more. */
private const val MAX_SHOWN = 99

/** One button of the bottom bar: its label and the tab it shows. */
private data class ShellTab(
    /** The button's label. */
    @StringRes val label: Int,
    /** The icon drawn for the tab. */
    val glyph: Glyph,
    /** The tab the button shows. */
    val tab: Tab,
    /** How many unread items the tab has; 0 hides the badge. */
    val badge: Int = 0,
)

/** Whether [this] screen shows the shell's top and bottom bars; full-screen screens draw their own. */
private fun NavKey.showsShellBars(): Boolean =
    this != SignIn &&
        this !is SignInAgain &&
        this !is Compose &&
        this !is EditProfile &&
        this !is Chat &&
        this !is Media &&
        this !is Scrobble

/**
 * The app's frame: a top bar with the active account and a bottom bar of tabs
 * around [content]. The tab whose back stack is shown is marked, on its first
 * screen and on every screen pushed on it. [currentKey] is the screen shown: the
 * bars are absent without an active account and on the full-screen screens:
 * [SignIn], [SignInAgain], [Compose], [EditProfile], [Chat], [Media] and
 * [Scrobble]. With the bars, a banner above [content] names an account that must sign in again.
 */
@Composable
fun ShellScaffold(
    state: ShellUiState,
    navigator: Navigator,
    currentKey: NavKey,
    actions: AccountActions,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val account = state.active.takeIf { currentKey.showsShellBars() }
    Scaffold(
        modifier = modifier,
        containerColor = WiredTheme.colors.background,
        contentColor = WiredTheme.colors.foreground,
        topBar = {
            account?.let { ShellTopBar(account = it, state = state, navigator = navigator, actions = actions) }
        },
        bottomBar = {
            if (account != null) {
                ShellBottomBar(navigator = navigator, unread = state.unreadNotifications)
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            if (account != null) {
                state.signedOut?.let { gone ->
                    SignedOutBanner(
                        account = gone,
                        onSignInAgain = { navigator.open(SignInAgain(server = gone.key.server.origin)) },
                    )
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) { content() }
        }
    }
}

/**
 * The top bar: the active account's avatar and handle, which open the account
 * switcher when tapped, and a ▾ that says it opens the account switcher;
 * TalkBack announces the action as switching account.
 */
@Composable
private fun ShellTopBar(
    account: StoredAccount,
    state: ShellUiState,
    navigator: Navigator,
    actions: AccountActions,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf<StoredAccount?>(null) }
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .background(WiredTheme.colors.barBackground)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ),
    ) {
        AccountRow(account = account, onClick = { isOpen = true })
        AccountSwitcher(
            state = state,
            navigator = navigator,
            actions = actions,
            menu = SwitcherMenu(isOpen = isOpen, onDismiss = { isOpen = false }),
            onSignOutRequest = { confirming = it },
        )
        confirming?.let { gone ->
            SignOutDialog(
                account = gone,
                onConfirm = {
                    confirming = null
                    actions.onSignOut(gone.key)
                },
                onDismiss = { confirming = null },
            )
        }
    }
}

/** The top bar's tappable row: [account]'s avatar and handle, then the ▾; [onClick] switches account. */
@Composable
private fun AccountRow(
    account: StoredAccount,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val switchLabel = stringResource(R.string.account_switch)
    Row(
        modifier =
            modifier
                .clickable(role = Role.Button, onClickLabel = switchLabel, onClick = onClick)
                .defaultMinSize(minHeight = TARGET_HEIGHT)
                .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(url = account.avatarUrl, contentDescription = null, size = TOP_BAR_AVATAR)
        Text(
            text = account.handle.toString(),
            color = WiredTheme.colors.barForeground,
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            text = stringResource(R.string.account_switcher_chevron),
            color = WiredTheme.colors.accent,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

/**
 * The bottom bar: five tabs under a thin line, the one [navigator] shows marked
 * and the notifications tab badged with the [unread] count.
 */
@Composable
private fun ShellBottomBar(
    navigator: Navigator,
    unread: Int,
    modifier: Modifier = Modifier,
) {
    val tabs =
        listOf(
            ShellTab(label = R.string.tab_home, glyph = Glyph.Home, tab = Tab.Home),
            ShellTab(
                label = R.string.tab_notifications,
                glyph = Glyph.Notifications,
                tab = Tab.Notifications,
                badge = unread,
            ),
            ShellTab(label = R.string.tab_search, glyph = Glyph.Search, tab = Tab.Search),
            ShellTab(label = R.string.tab_messages, glyph = Glyph.Messages, tab = Tab.Messages),
            ShellTab(label = R.string.tab_me, glyph = Glyph.Account, tab = Tab.Me),
        )
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(WiredTheme.colors.barBackground)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                ),
    ) {
        HorizontalDivider(thickness = 1.dp, color = WiredTheme.colors.borderIdle)
        Row(modifier = Modifier.fillMaxWidth()) {
            tabs.forEach { tab ->
                TabButton(
                    tab = tab,
                    isCurrent = navigator.currentTab == tab.tab,
                    onClick = { navigator.switchTab(tab.tab) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** One tab of the bottom bar: its icon over a small label, announced as a selectable tab. */
@Composable
private fun TabButton(
    tab: ShellTab,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .selectable(selected = isCurrent, role = Role.Tab, onClick = onClick)
                .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BadgedBox(badge = { if (tab.badge > 0) UnreadBadge(count = tab.badge) }) {
            Icon(
                painter = painterResource(tab.glyph.drawable),
                contentDescription = null,
                modifier = Modifier.size(TAB_ICON_SIZE),
                tint = if (isCurrent) WiredTheme.colors.borderFocus else WiredTheme.colors.iconIdle,
            )
        }
        Text(
            text = stringResource(tab.label),
            style = MaterialTheme.typography.labelSmall,
            color = if (isCurrent) WiredTheme.colors.borderFocus else WiredTheme.colors.barForeground,
            maxLines = 1,
        )
    }
}

/** The number [count] of unread items on a tab's icon, read out as such. */
@Composable
private fun UnreadBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    val described = pluralStringResource(R.plurals.tab_unread, count, count)
    Badge(
        modifier = modifier.clearAndSetSemantics { contentDescription = described },
        containerColor = WiredTheme.colors.accent,
        contentColor = WiredTheme.colors.background,
    ) {
        Text(
            text = if (count > MAX_SHOWN) stringResource(R.string.tab_badge_overflow) else count.toString(),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
