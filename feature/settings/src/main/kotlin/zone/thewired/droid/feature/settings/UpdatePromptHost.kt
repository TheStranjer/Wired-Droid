package zone.thewired.droid.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import zone.thewired.droid.core.update.UpdateStatus

/**
 * Shows over whatever is on screen the release that is out, then how its install goes. Each time the app is shown
 * it tells [viewModel], which checks for a newer release when one is due.
 */
@Composable
public fun UpdatePromptHost(
    modifier: Modifier = Modifier,
    viewModel: UpdatePromptViewModel = hiltViewModel(),
) {
    LifecycleStartEffect(viewModel) {
        viewModel.onForeground()
        onStopOrDispose { }
    }
    val release = viewModel.offer.collectAsStateWithLifecycle().value
    val status = viewModel.status.collectAsStateWithLifecycle().value
    // One place for both the download and the install, so that hiding one hides the other.
    val codeUnderWay = status.codeUnderWay()
    when {
        release != null -> {
            UpdateOfferDialog(
                release = release,
                onUpdate = viewModel::install,
                onLater = viewModel::later,
                onSkip = viewModel::skip,
                modifier = modifier,
            )
        }

        codeUnderWay != null -> {
            var isHidden by rememberSaveable(codeUnderWay) { mutableStateOf(false) }
            if (!isHidden) {
                UpdateProgressDialog(status = status, onHide = { isHidden = true }, modifier = modifier)
            }
        }

        status is UpdateStatus.InstallFailed -> {
            var isClosed by rememberSaveable(status.release.version.code, status.reason) { mutableStateOf(false) }
            if (!isClosed) {
                UpdateFailedDialog(status = status, onClose = { isClosed = true }, modifier = modifier)
            }
        }
    }
}

/** The version code of the release being downloaded or installed, or null when none is. */
private fun UpdateStatus.codeUnderWay(): Int? =
    when {
        this is UpdateStatus.Downloading -> release.version.code
        this is UpdateStatus.Installing -> release.version.code
        else -> null
    }
