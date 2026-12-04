package zone.thewired.droid.navigation.entries

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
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
import zone.thewired.droid.navigation.SignInAgain
import zone.thewired.droid.signin.BrowserLauncher

/**
 * Registers the SignIn and SignInAgain destinations: the sign-in screen of `feature/signin`, which opens
 * the server's authorization page with [browserLauncher]; SignInAgain starts at once for its server. The
 * view model comes from Hilt, inside the destination's own view model scope, unless a [factory] is given;
 * tests pass a factory of fakes. Screen readers announce the screen as "sign in" when it appears.
 */
internal fun EntryProviderScope<NavKey>.signInEntry(
    browserLauncher: BrowserLauncher,
    factory: ViewModelProvider.Factory?,
) {
    entry<SignIn> { SignInPane(browserLauncher, factory) }
    entry<SignInAgain> { key -> SignInPane(browserLauncher, factory, server = key.server) }
}

/** The sign-in screen of one destination; with a [server] it starts signing in to it at once. */
@Composable
private fun SignInPane(
    browserLauncher: BrowserLauncher,
    factory: ViewModelProvider.Factory?,
    modifier: Modifier = Modifier,
    server: String? = null,
) {
    val context = LocalContext.current
    val title = stringResource(R.string.sign_in_title)
    val model = factory?.let { given -> viewModel<SignInViewModel>(factory = given) } ?: hiltViewModel()
    if (server != null) {
        SideEffect(key1 = model, key2 = server) { model.signInAgainTo(server) }
    }
    SignInRoute(
        onOpenBrowser = { url -> browserLauncher.open(context, url) },
        modifier = modifier.semantics { paneTitle = title },
        viewModel = model,
    )
}
