package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update

/** Attaches the files at [uris] and uploads them; files beyond the server's limit are ignored, all beside a poll. */
public fun ComposeViewModel.addMedia(uris: List<String>) {
    uploads.add(uris)
}

/** Sets the description of the attachment [localId]; once the file is uploaded the description is sent and stays. */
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

/** Uploads the failed attachment [localId] again. */
public fun ComposeViewModel.retryUpload(localId: String) {
    uploads.retry(localId)
}

/** Flips whether the media is hidden until the reader asks. */
public fun ComposeViewModel.toggleSensitive() {
    mutableState.update { it.withSensitiveToggled() }
}
