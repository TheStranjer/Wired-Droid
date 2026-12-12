package zone.thewired.droid.feature.admin.reports

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems

/**
 * The reports of the server of the account whose `storageKey` is [account], wired to its view model, which Hilt
 * builds unless [viewModelFactory] is given (tests). [handle] names the account in the header, and [onOpenReport]
 * opens the report with the given id.
 */
@Composable
public fun ReportsRoute(
    account: String,
    handle: String?,
    onBack: () -> Unit,
    onOpenReport: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: ReportsViewModel.Factory -> factory.create(account = account) }
    val given = viewModelFactory?.let { viewModel<ReportsViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val reports = viewModel.reports.collectAsLazyPagingItems()
    val actions =
        remember(viewModel, onBack, onOpenReport) {
            ReportsActions(onBack = onBack, onSelectFilter = viewModel::selectFilter, onOpen = onOpenReport)
        }
    ReportsScreen(account = handle, filter = filter, reports = reports, actions = actions, modifier = modifier)
}
