package zone.thewired.droid.feature.autoscrobble

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Shows the listen waiting to be checked, if any, over whatever is on screen, and tells [viewModel] while the app
 * is in front so notifications stay away meanwhile.
 */
@Composable
public fun ListenPromptHost(
    modifier: Modifier = Modifier,
    viewModel: ListenPromptViewModel = hiltViewModel(),
) {
    LifecycleStartEffect(viewModel) {
        viewModel.setVisible(isVisible = true)
        onStopOrDispose { viewModel.setVisible(isVisible = false) }
    }
    val prompt by viewModel.prompt.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel) {
            ListenPromptActions(
                onTitleChange = viewModel::setTitle,
                onArtistChange = viewModel::setArtist,
                onAlbumChange = viewModel::setAlbum,
                onPost = viewModel::post,
                onSkip = viewModel::skip,
            )
        }
    prompt?.let { state -> ListenPromptDialog(state = state, actions = actions, modifier = modifier) }
}
