package zone.thewired.droid.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.designsystem.component.Avatar
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space around the list and between its items. */
private val LIST_SPACING = 12.dp

/** The space between the parts of one account. */
private val ENTRY_SPACING = 8.dp

/**
 * Every account in [state], each with switch and sign-out buttons, then the active account's posting
 * defaults, the timeline it opens on and a button to add an account.
 */
@Composable
public fun AccountsScreen(
    state: AccountsUiState,
    actions: AccountsActions,
    modifier: Modifier = Modifier,
) {
    // The storage key of the account being asked about; accounts themselves cannot be saved.
    var confirming by rememberSaveable { mutableStateOf<String?>(null) }
    LazyColumn(
        modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding(),
        contentPadding = PaddingValues(LIST_SPACING),
        verticalArrangement = Arrangement.spacedBy(LIST_SPACING),
    ) {
        item { PromptHeader(title = stringResource(R.string.accounts_title)) }
        if (state.accounts.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.accounts_empty),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        items(state.accounts, key = { it.key.storageKey }) { account ->
            AccountEntry(
                account = account,
                isActive = account.key == state.activeKey,
                onSwitch = { actions.onSwitch(account.key) },
                onSignOutRequest = { confirming = account.key.storageKey },
            )
        }
        item(key = "wired:accounts:defaults") { PostingDefaultsSection(state = state, actions = actions) }
        item(key = "wired:accounts:opens-on") { DefaultTimelineSection(state = state, actions = actions) }
        item { BracketButton(label = stringResource(R.string.accounts_add), onClick = actions.onAdd) }
    }
    state.accounts.firstOrNull { it.key.storageKey == confirming }?.let { account ->
        AccountSignOutDialog(
            account = account,
            onConfirm = {
                confirming = null
                actions.onSignOut(account.key)
            },
            onDismiss = { confirming = null },
        )
    }
}

/**
 * One account: its avatar, name and handle, then a note that it is active or the button that switches to it,
 * then the button that asks to sign it out.
 */
@Composable
private fun AccountEntry(
    account: StoredAccount,
    isActive: Boolean,
    onSwitch: () -> Unit,
    onSignOutRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = false) { selected = isActive },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ENTRY_SPACING),
    ) {
        Avatar(url = account.avatarUrl, contentDescription = null)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.displayName.ifBlank { account.handle.toString() },
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = account.handle.toString(),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        if (isActive) {
            Text(
                text = stringResource(R.string.accounts_active),
                color = WiredTheme.colors.accent,
                style = MaterialTheme.typography.labelMedium,
            )
        } else {
            BracketButton(label = stringResource(R.string.accounts_switch), onClick = onSwitch)
        }
        BracketButton(label = stringResource(R.string.accounts_sign_out), onClick = onSignOutRequest)
    }
}
