package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.media.ImageRoute
import zone.thewired.droid.feature.media.MediaRoute
import zone.thewired.droid.navigation.ImageView
import zone.thewired.droid.navigation.Media
import zone.thewired.droid.navigation.Navigator

/**
 * Registers the Media destination: the full-screen viewer of one attachment of a post, from
 * `feature/media`, which closes by going back through [navigator]. [accountHandle] is the active
 * account's handle. Its view model comes from Hilt unless a [factory] is given; tests pass a factory of
 * fakes.
 */
internal fun EntryProviderScope<NavKey>.mediaEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
    accountHandle: String?,
) {
    entry<Media> { key ->
        val title = stringResource(R.string.media_title)
        MediaRoute(
            account = key.account,
            postId = key.postId,
            index = key.index,
            onClose = navigator::back,
            accountHandle = accountHandle,
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}

/** Registers the ImageView destination: one image full screen in the media viewer, closed by going back. */
internal fun EntryProviderScope<NavKey>.imageViewEntry(
    navigator: Navigator,
    accountHandle: String?,
) {
    entry<ImageView> { key ->
        val title = stringResource(R.string.media_title)
        ImageRoute(
            url = key.url,
            description = key.description,
            onClose = navigator::back,
            accountHandle = accountHandle,
            modifier = Modifier.semantics { paneTitle = title },
        )
    }
}
