package zone.thewired.droid.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** The accounts screen wired to [viewModel]; [onAddAccount] opens sign-in. */
@Composable
public fun AccountsRoute(
    viewModel: AccountsViewModel,
    onAddAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel, onAddAccount) {
            AccountsActions(
                onSwitch = viewModel::switchTo,
                onSignOut = viewModel::signOut,
                onAdd = onAddAccount,
                onSetVisibility = viewModel::setDefaultVisibility,
                onSetSensitive = viewModel::setDefaultSensitive,
                onSetDefaultTimeline = viewModel::setDefaultTimeline,
            )
        }
    AccountsScreen(state = state, actions = actions, modifier = modifier)
}
