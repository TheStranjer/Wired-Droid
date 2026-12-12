package zone.thewired.droid.feature.admin.users

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The account [userId] of the server of the account whose `storageKey` is [account], wired to its view model, which
 * Hilt builds unless [viewModelFactory] is given (tests). [handle] names the signed-in account in the header;
 * [onOpenProfile] opens an account's public profile by id, or is null while the app has none.
 */
@Composable
public fun UserRoute(
    account: String,
    userId: String,
    handle: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenProfile: ((String) -> Unit)? = null,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: UserViewModel.Factory -> factory.create(account = account, userId = userId) }
    val given = viewModelFactory?.let { viewModel<UserViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel, onBack, onOpenProfile) {
            UserActions(
                onBack = onBack,
                onRetry = viewModel::reload,
                onPerform = viewModel::perform,
                onTogglePolicy = viewModel::togglePolicy,
                onDismissError = viewModel::dismissError,
                onOpenProfile = onOpenProfile,
            )
        }
    UserScreen(
        state = state,
        account = handle,
        now = rememberNow(),
        actions = actions,
        modifier = modifier,
    )
}
