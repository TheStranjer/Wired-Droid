package zone.thewired.droid.feature.profile

import android.net.Uri

/** Uses the avatar the picker returned; a null [uri] means the person backed out and changes nothing. */
internal fun EditProfileViewModel.onAvatarResult(uri: Uri?) {
    listOfNotNull(uri).forEach { picked -> onAvatarPicked(picked) }
}

/** Uses the header image the picker returned; a null [uri] means the person backed out and changes nothing. */
internal fun EditProfileViewModel.onHeaderResult(uri: Uri?) {
    listOfNotNull(uri).forEach { picked -> onHeaderPicked(picked) }
}
