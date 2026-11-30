package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.signin.SignInRoute
import zone.thewired.droid.feature.signin.SignInViewModel
import zone.thewired.droid.navigation.SignIn
import zone.thewired.droid.signin.BrowserLauncher

/**
 * Registers the SignIn destination: the sign-in screen of `feature/signin`, which opens the server's
 * authorization page with [browserLauncher]. Its view model comes from Hilt, inside the destination's
 * own view model scope, unless a [factory] is given; tests pass a factory of fakes.
 * Screen readers announce the screen as "sign in" when it appears.
 */
internal fun EntryProviderScope<NavKey>.signInEntry(
    browserLauncher: BrowserLauncher,
    factory: ViewModelProvider.Factory?,
) {
    entry<SignIn> {
        val context = LocalContext.current
        val title = stringResource(R.string.sign_in_title)
        val model = factory?.let { given -> viewModel<SignInViewModel>(factory = given) } ?: hiltViewModel()
        SignInRoute(
            onOpenBrowser = { url -> browserLauncher.open(context, url) },
            modifier = Modifier.semantics { paneTitle = title },
            viewModel = model,
        )
    }
}
