package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.compose.DraftsRoute
import zone.thewired.droid.navigation.Drafts
import zone.thewired.droid.navigation.Navigator

/**
 * Registers the Drafts destination: the kept drafts of `feature/compose`. Resuming one opens the composer
 * on it through [navigator]; back leaves. Its view model comes from Hilt unless a [factory] is given; tests
 * pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.draftsEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<Drafts> { key ->
        val title = stringResource(R.string.drafts_pane_title)
        DraftsRoute(
            account = key.account,
            onResume = { target -> resumeDraft(navigator = navigator, account = key.account, target = target) },
            onBack = navigator::back,
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
