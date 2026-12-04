package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.ui.post.PostNavigation

/** Where a profile can send the reader; the app shell decides what each destination is. */
public data class ProfileNavigation(
    /** Where the posts of the profile and the links of its bio send the reader. */
    val post: PostNavigation,
    /** Opens the editor of the signed-in account's own profile. */
    val onEditProfile: () -> Unit,
    /** Opens every listen of the account with this id. */
    val onOpenListens: (accountId: String) -> Unit,
)
