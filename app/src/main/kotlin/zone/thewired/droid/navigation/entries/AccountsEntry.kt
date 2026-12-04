package zone.thewired.droid.navigation.entries

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.settings.AccountsRoute
import zone.thewired.droid.feature.settings.AccountsViewModel
import zone.thewired.droid.navigation.Accounts
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.SignIn

/**
 * Registers the Accounts destination: the accounts screen of `feature/settings`. Its view model comes from Hilt
 * unless a [factory] is given; tests pass a factory of fakes. Adding an account opens sign-in through [navigator].
 */
internal fun EntryProviderScope<NavKey>.accountsEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<Accounts> {
        val model = factory?.let { given -> viewModel<AccountsViewModel>(factory = given) } ?: hiltViewModel()
        AccountsRoute(viewModel = model, onAddAccount = { navigator.open(SignIn) })
    }
}
