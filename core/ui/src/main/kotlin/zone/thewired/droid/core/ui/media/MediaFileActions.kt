package zone.thewired.droid.core.ui.media

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import kotlinx.coroutines.launch
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.ui.R

/** What a screen calls to save or share an attachment; reports to the reader through a snackbar. */
public data class MediaFileActions internal constructor(
    /** Starts saving the attachment to shared storage. */
    public val save: (MediaAttachment) -> Unit,
    /** Downloads the attachment and offers the file in the share sheet. */
    public val share: (MediaAttachment) -> Unit,
)

/** The actions to save and share attachments, reporting to the reader through [snackbar]. */
@Composable
public fun rememberMediaFileActions(snackbar: SnackbarHostState): MediaFileActions {
    val context = LocalContext.current
    return rememberMediaFileActions(snackbar = snackbar, files = remember(context) { MediaFiles(context) })
}

/** The actions to save and share attachments with [files], reporting to the reader through [snackbar]. */
@Composable
internal fun rememberMediaFileActions(
    snackbar: SnackbarHostState,
    files: MediaFiles,
): MediaFileActions {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    return remember(snackbar, files, context, resources, scope) {
        MediaFileActions(
            save = { media ->
                val message =
                    when (val result = files.save(media)) {
                        is SaveResult.Started -> resources.getString(R.string.media_saving, result.folder)
                        SaveResult.Refused -> resources.getString(R.string.media_file_failed)
                    }
                scope.launch { snackbar.showSnackbar(message) }
            },
            share = { media ->
                scope.launch {
                    val intent = files.shareIntent(media)
                    if (intent == null) {
                        snackbar.showSnackbar(resources.getString(R.string.media_file_failed))
                    } else {
                        context.startActivity(intent)
                    }
                }
            },
        )
    }
}
