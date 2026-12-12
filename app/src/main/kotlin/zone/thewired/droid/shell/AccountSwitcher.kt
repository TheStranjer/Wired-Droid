package zone.thewired.droid.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import zone.thewired.droid.R
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.designsystem.component.WiredDropdownMenu
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.navigation.Accounts
import zone.thewired.droid.navigation.Bookmarks
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Settings
import zone.thewired.droid.navigation.SignIn

/** Marks the active account in the list; the other rows get blanks of the same width. */
private const val CURRENT_MARK = "> "

/** Blanks that line a row up with the marked one. */
private const val OTHER_MARK = "  "

/**
 * The menu behind the top bar: one row per account with the active one marked
 * and its unread count badged, then adding an account, the active one's bookmarks,
 * signing it out (after asking), managing the accounts and the settings. Opening it
 * asks for fresh counts through [actions].
 */
@Composable
fun AccountSwitcher(
    state: ShellUiState,
    navigator: Navigator,
    actions: AccountActions,
    menu: SwitcherMenu,
    onSignOutRequest: (StoredAccount) -> Unit,
    modifier: Modifier = Modifier,
) {
    SideEffect(key1 = menu.isOpen) {
        if (menu.isOpen) actions.onRefreshUnread()
    }
    if (menu.isOpen) OverlayPresence()
    WiredDropdownMenu(isExpanded = menu.isOpen, onDismissRequest = menu.onDismiss, modifier = modifier) {
        state.accounts.forEach { account ->
            val isCurrent = account.key == state.active?.key
            SwitcherItem(
                text = "${if (isCurrent) CURRENT_MARK else OTHER_MARK}${account.handle}",
                isSelected = isCurrent,
                unread = state.unreadByAccount[account.key] ?: 0,
                onClick = {
                    menu.onDismiss()
                    actions.onSwitchAccount(account.key)
                },
            )
        }
        HorizontalDivider(color = WiredTheme.colors.borderIdle)
        SwitcherItem(
            text = stringResource(R.string.account_add),
            onClick = {
                menu.onDismiss()
                navigator.openFromMenu(SignIn)
            },
        )
        state.active?.let { active ->
            ActiveAccountItems(
                active = active,
                navigator = navigator,
                onDismiss = menu.onDismiss,
                onSignOutRequest = onSignOutRequest,
            )
        }
        SwitcherItem(
            text = stringResource(R.string.account_manage),
            onClick = {
                menu.onDismiss()
                navigator.openFromMenu(Accounts)
            },
        )
        SwitcherItem(
            text = stringResource(R.string.settings_title),
            onClick = {
                menu.onDismiss()
                navigator.openFromMenu(Settings)
            },
        )
    }
}

/** The rows about the [active] account: its bookmarks, and signing it out (after asking). */
@Composable
private fun ActiveAccountItems(
    active: StoredAccount,
    navigator: Navigator,
    onDismiss: () -> Unit,
    onSignOutRequest: (StoredAccount) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SwitcherItem(
            text = stringResource(R.string.bookmarks_title),
            onClick = {
                onDismiss()
                navigator.openFromMenu(Bookmarks(account = active.key.storageKey))
            },
        )
        SwitcherItem(
            text = stringResource(R.string.account_sign_out),
            onClick = {
                onDismiss()
                onSignOutRequest(active)
            },
        )
    }
}

/**
 * One row of the account menu: [text] in the monospace face, at least 48dp tall;
 * [unread] above zero shows as a badge at its end.
 */
@Composable
private fun SwitcherItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    unread: Int = 0,
) {
    // Null, not an empty slot, without a badge: an empty one would still take an icon's space.
    val badge: (@Composable () -> Unit)? =
        if (unread > 0) {
            { UnreadBadge(count = unread) }
        } else {
            null
        }
    DropdownMenuItem(
        text = {
            Text(
                text = text,
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.labelLarge,
            )
        },
        onClick = onClick,
        modifier = modifier.semantics { selected = isSelected },
        trailingIcon = badge,
    )
}
