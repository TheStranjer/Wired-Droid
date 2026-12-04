package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update

/** Attaches the files at [uris] and uploads them; files beyond the server's limit are ignored, all beside a poll. */
public fun ComposeViewModel.addMedia(uris: List<String>) {
    uploads.add(uris)
}

/** Sets the description of the attachment [localId]; a change after the upload is sent before the post. */
public fun ComposeViewModel.setDescription(
    localId: String,
    text: String,
) {
    mutableState.update { it.withDescription(localId, text) }
}

/** Removes the attachment [localId] from the draft. */
public fun ComposeViewModel.removeMedia(localId: String) {
    mutableState.update { it.withoutAttachment(localId) }
}

/** Hides the note about files of a restored draft that expired. */
public fun ComposeViewModel.dismissExpiredMedia() {
    mutableState.update { it.copy(expiredMediaCount = 0) }
}

/** Uploads the failed attachment [localId] again. */
public fun ComposeViewModel.retryUpload(localId: String) {
    uploads.retry(localId)
}

/** Flips whether the media is hidden until the reader asks. */
public fun ComposeViewModel.toggleSensitive() {
    mutableState.update { it.withSensitiveToggled() }
}
