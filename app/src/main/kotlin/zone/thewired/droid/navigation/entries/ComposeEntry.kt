package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.compose.ComposeRoute
import zone.thewired.droid.navigation.Compose
import zone.thewired.droid.navigation.Navigator

/**
 * Registers the Compose destination: the composer of `feature/compose`, for a new post, a reply or a quote.
 * It goes back through [navigator] once the post was sent or the reader closes it. Its view model
 * comes from Hilt unless a [factory] is given; tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.composeEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<Compose> { key ->
        val title = stringResource(R.string.compose_title)
        ComposeRoute(
            account = key.account,
            replyToId = key.replyToId,
            quoteId = key.quoteId,
            onFinish = navigator::back,
            onClose = navigator::back,
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
