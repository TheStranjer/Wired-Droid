package zone.thewired.droid.feature.admin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities

/**
 * The admin panel's home for the active account, whose handle is [account]: it shows the sections of [available]
 * (those the app can open) that the account may use, read from `LocalAccountCapabilities`. [onOpen] opens one,
 * [onBack] leaves. While the account's token lacks admin access it offers the admin sign-in instead, and calls
 * [onOpenBrowser] with the address to open for it. Hilt builds the view model unless [viewModelFactory] is given
 * (tests).
 */
@Composable
public fun AdminHomeRoute(
    account: String?,
    available: AdminSections,
    onOpen: (AdminSection) -> Unit,
    onBack: () -> Unit,
    onOpenBrowser: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val given = viewModelFactory?.let { viewModel<AdminAccessViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenBrowser by rememberUpdatedState(onOpenBrowser)
    LaunchedEffect(viewModel) {
        viewModel.browserUrls.collect { url -> currentOnOpenBrowser(url) }
    }
    val capabilities = LocalAccountCapabilities.current
    val sections = AdminSection.entries.filter { it in available.items && capabilities.has(it.capability) }
    AdminHomeScreen(
        sections = AdminSections(sections),
        account = account,
        onOpen = onOpen,
        onBack = onBack,
        modifier = modifier,
        isGrantNeeded = state.isGrantNeeded,
        isStarting = state.isStarting,
        hasError = state.error != null,
        onGrant = viewModel::grant,
    )
}
