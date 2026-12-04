package zone.thewired.droid.feature.compose

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space between attachments and between the parts of one. */
private val ATTACHMENT_GAP = 8.dp

/** The width and height of a preview. */
private val PREVIEW_SIZE = 72.dp

/** The corner radius of a preview. */
private val PREVIEW_CORNER = 4.dp

/**
 * The banner that says [count] files of a restored draft expired on the server, with a button to hide it;
 * nothing when [count] is 0. It stands apart from [AttachmentList], so it shows when every file expired.
 */
@Composable
internal fun ExpiredMediaNote(
    count: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (count == 0) return
    ErrorBanner(
        message = pluralStringResource(id = R.plurals.compose_media_expired, count = count, count),
        modifier = modifier,
        onDismiss = onDismiss,
    )
}

/** The attachments of [state], each with its preview, description field and buttons; nothing without any. */
@Composable
internal fun AttachmentList(
    state: ComposeUiState,
    actions: MediaActions,
    modifier: Modifier = Modifier,
) {
    if (state.attachments.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ATTACHMENT_GAP)) {
        state.attachments.forEach { attachment ->
            key(attachment.localId) { AttachmentEditor(attachment = attachment, actions = actions) }
        }
    }
}

/**
 * One attachment: a preview of the file, the field for its description, a progress bar while it uploads
 * or the server processes it, and the buttons to remove it or, after a failure, to try again. The
 * description can change until the post is sent; once the server has the file, a note under the field says
 * whether it has the description too.
 */
@Composable
private fun AttachmentEditor(
    attachment: AttachmentState,
    actions: MediaActions,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PREVIEW_CORNER)
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ATTACHMENT_GAP)) {
        AsyncImage(
            model = attachment.uri,
            contentDescription = null,
            modifier =
                Modifier
                    .size(PREVIEW_SIZE)
                    .clip(shape)
                    .border(width = 1.dp, color = WiredTheme.colors.borderIdle, shape = shape),
            contentScale = ContentScale.Crop,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ATTACHMENT_GAP)) {
            // The server has the file exactly when it has a media id, and only then is there something to say.
            val isOnServer = attachment.status.isOnServer
            val note: (@Composable () -> Unit)? =
                if (isOnServer) {
                    { DescriptionNote(isChanged = attachment.isDescriptionChanged) }
                } else {
                    null
                }
            OutlinedTextField(
                value = attachment.description,
                onValueChange = { actions.onDescriptionChange(attachment.localId, it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.compose_description_hint)) },
                supportingText = note,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            AttachmentStatusLine(attachment = attachment, actions = actions)
        }
    }
}

/** The note under the description of a file the server has: sent as shown, or changed and sent with the post. */
@Composable
private fun DescriptionNote(
    isChanged: Boolean,
    modifier: Modifier = Modifier,
) {
    val text = if (isChanged) R.string.compose_description_pending else R.string.compose_description_sent
    Text(text = stringResource(text), modifier = modifier)
}

/**
 * A progress bar while [attachment] uploads or is processed (which it then says), or what failed and the
 * button to retry; then the remove button.
 */
@Composable
private fun AttachmentStatusLine(
    attachment: AttachmentState,
    actions: MediaActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ATTACHMENT_GAP)) {
        val isProcessing = attachment.status is AttachmentStatus.Processing
        if (attachment.status is AttachmentStatus.Uploading || isProcessing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ATTACHMENT_GAP),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isProcessing) {
                Text(
                    text = stringResource(R.string.compose_processing),
                    modifier = Modifier.weight(1f),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            if (attachment.status is AttachmentStatus.Failed) {
                Text(
                    text = stringResource(R.string.compose_upload_failed),
                    modifier = Modifier.weight(1f),
                    color = WiredTheme.colors.error,
                    style = MaterialTheme.typography.labelLarge,
                )
                BracketButton(
                    label = stringResource(R.string.compose_retry),
                    onClick = { actions.onRetry(attachment.localId) },
                )
            }
            BracketButton(
                label = stringResource(R.string.compose_remove),
                onClick = { actions.onRemove(attachment.localId) },
            )
        }
    }
}
