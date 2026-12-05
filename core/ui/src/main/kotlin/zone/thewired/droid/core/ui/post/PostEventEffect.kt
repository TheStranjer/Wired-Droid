package zone.thewired.droid.core.ui.post

import android.content.res.Resources
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import zone.thewired.droid.core.ui.R

/**
 * Carries out a post list's [events]: navigation through [navigation], web addresses through the platform's
 * URI handler, and as a message in [snackbar] the notices, the failures, named by their error ("that did not
 * work: not found"), and the addresses nothing could open.
 */
@Composable
public fun PostEventEffect(
    events: Flow<PostNavigationEvent>,
    navigation: PostNavigation,
    snackbar: SnackbarHostState,
) {
    val currentNavigation by rememberUpdatedState(navigation)
    val uriHandler = LocalUriHandler.current
    val resources = LocalResources.current
    LaunchedEffect(events) {
        events.collect { event ->
            val isDone = currentNavigation.handle(event) || uriHandler.tryOpen(event)
            if (!isDone) launch { snackbar.showSnackbar(resources.message(event)) }
        }
    }
}

/** Opens the address of [event], when it is one, and says whether anything could open it. */
private fun UriHandler.tryOpen(event: PostNavigationEvent): Boolean {
    val url = (event as? PostNavigationEvent.OpenUrl)?.url ?: return false
    return try {
        openUri(url)
        true
    } catch (ignored: IllegalArgumentException) {
        false
    }
}

/**
 * What to say about [event]: a notice's own text, why something failed, or, for an address left over, that
 * nothing opens it.
 */
private fun Resources.message(event: PostNavigationEvent): String =
    when (event) {
        is PostNavigationEvent.Notice -> {
            getString(event.notice.message)
        }

        is PostNavigationEvent.ShowError -> {
            getString(R.string.post_action_failed, getString(event.error.labelRes()))
        }

        is PostNavigationEvent.OpenThread, is PostNavigationEvent.OpenProfile, is PostNavigationEvent.OpenMedia,
        is PostNavigationEvent.Reply, is PostNavigationEvent.Quote, is PostNavigationEvent.OpenEngagement,
        is PostNavigationEvent.OpenHashtag, is PostNavigationEvent.OpenUrl, is PostNavigationEvent.Edit,
        -> {
            getString(R.string.post_link_failed)
        }
    }
