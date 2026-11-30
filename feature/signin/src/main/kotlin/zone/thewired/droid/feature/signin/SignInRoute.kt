package zone.thewired.droid.feature.signin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The sign-in screen wired to [viewModel]: it shows the view model's state, passes what the person types
 * and presses to it, and calls [onOpenBrowser] with the address to open once the view model has one.
 */
@Composable
public fun SignInRoute(
    onOpenBrowser: (String) -> Unit,
    viewModel: SignInViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenBrowser by rememberUpdatedState(onOpenBrowser)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SignInEvent.OpenBrowser -> currentOnOpenBrowser(event.url)
            }
        }
    }
    SignInScreen(
        state = state,
        onAddressChange = viewModel::onAddressChange,
        onConnect = viewModel::connect,
        modifier = modifier,
    )
}
