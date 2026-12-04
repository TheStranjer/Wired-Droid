package zone.thewired.droid.shell

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import zone.thewired.droid.R
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.navigation.Bookmarks
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Settings
import zone.thewired.droid.navigation.SignIn

/** Marks the active account in the list; the other rows get blanks of the same width. */
private const val CURRENT_MARK = "> "

/** Blanks that line a row up with the marked one. */
private const val OTHER_MARK = "  "

/**
 * The menu behind the top bar: one row per account with the active one marked,
 * then adding an account, the active one's bookmarks, signing it out (after asking)
 * and the settings.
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
    DropdownMenu(expanded = menu.isOpen, onDismissRequest = menu.onDismiss, modifier = modifier) {
        state.accounts.forEach { account ->
            val isCurrent = account.key == state.active?.key
            SwitcherItem(
                text = "${if (isCurrent) CURRENT_MARK else OTHER_MARK}${account.handle}",
                isSelected = isCurrent,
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
                navigator.open(SignIn)
            },
        )
        state.active?.let { active ->
            SwitcherItem(
                text = stringResource(R.string.bookmarks_title),
                onClick = {
                    menu.onDismiss()
                    navigator.open(Bookmarks(account = active.key.storageKey))
                },
            )
            SwitcherItem(
                text = stringResource(R.string.account_sign_out),
                onClick = {
                    menu.onDismiss()
                    onSignOutRequest(active)
                },
            )
        }
        SwitcherItem(
            text = stringResource(R.string.settings_title),
            onClick = {
                menu.onDismiss()
                navigator.open(Settings)
            },
        )
    }
}

/** One row of the account menu: [text] in the monospace face, at least 48dp tall. */
@Composable
private fun SwitcherItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
) {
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
    )
}
