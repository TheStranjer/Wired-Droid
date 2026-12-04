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
 * URI handler, and failures as a message in [snackbar] that names the error ("that did not work: not found")
 * or says that nothing could open the address.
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
            if (!isDone) launch { snackbar.showSnackbar(resources.failureMessage(event)) }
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

/** Why [event] could not be carried out: the failure's own label, or that nothing opens the address. */
private fun Resources.failureMessage(event: PostNavigationEvent): String {
    val error = (event as? PostNavigationEvent.ShowError)?.error ?: return getString(R.string.post_link_failed)
    return getString(R.string.post_action_failed, getString(error.labelRes()))
}
