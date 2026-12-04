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
 * is in front so notifications stay away meanwhile. With no listen waiting, it asks which player counts when
 * [choiceViewModel] has players competing. While [isPaused] (the reader is writing), it shows nothing; what waits
 * is shown once it is false again.
 */
@Composable
public fun ListenPromptHost(
    modifier: Modifier = Modifier,
    isPaused: Boolean = false,
    viewModel: ListenPromptViewModel = hiltViewModel(),
    choiceViewModel: PlayerChoiceViewModel = hiltViewModel(),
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
                onLater = viewModel::later,
            )
        }
    val choice by choiceViewModel.state.collectAsStateWithLifecycle()
    // One dialog at a time. The listen comes first: it is already counted, and the choice comes back after it.
    val listen = prompt
    when {
        isPaused -> {
            // Nothing pops up over what the reader is writing.
        }

        listen != null -> {
            ListenPromptDialog(state = listen, actions = actions, modifier = modifier)
        }

        choice.options.isNotEmpty() -> {
            PlayerChoiceDialog(
                state = choice,
                onChoose = choiceViewModel::choose,
                onNotNow = choiceViewModel::notNow,
                modifier = modifier,
            )
        }
    }
}
