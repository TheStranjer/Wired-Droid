package zone.thewired.droid.feature.autoscrobble

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Asks once whether to auto-scrobble, over whatever screen calls it, while the reader hasn't decided. When the
 * reader says yes, [onOpenSettings] opens the auto-scrobble settings so they can grant notification access.
 */
@Composable
public fun AutoScrobbleOffer(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AutoScrobbleOfferViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenSettings by rememberUpdatedState(onOpenSettings)
    LaunchedEffect(viewModel) {
        viewModel.openSettings.collect { currentOnOpenSettings() }
    }
    val actions =
        remember(viewModel) {
            AutoScrobbleOfferActions(
                onAccept = viewModel::accept,
                onDecline = viewModel::decline,
                onToggle = viewModel::toggle,
                onConfirmAccounts = viewModel::confirmAccounts,
                onBack = viewModel::back,
                onDismiss = viewModel::dismiss,
            )
        }
    if (state.isShown) {
        AutoScrobbleOfferDialog(state = state, actions = actions, modifier = modifier)
    }
}
