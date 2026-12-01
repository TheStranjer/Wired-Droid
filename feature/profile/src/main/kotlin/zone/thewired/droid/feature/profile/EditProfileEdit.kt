package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.protocol.session.ProfileEdit
import zone.thewired.droid.core.protocol.session.ProfileFieldEdit

/** The edit as typed and picked, without the field rows that are empty. */
internal fun EditProfileViewModel.collectEdit(): ProfileEdit =
    ProfileEdit(
        displayName = displayName.text.toString(),
        note = note.text.toString(),
        fields =
            fields
                .map { ProfileFieldEdit(name = it.name.text.toString(), value = it.value.text.toString()) }
                .filterNot { it.name.isBlank() && it.value.isBlank() },
        avatar = state.value.pendingAvatar,
        header = state.value.pendingHeader,
    )
