package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.ui.post.PostNavigation

/** Where a profile can send the reader; the app shell decides what each destination is. */
public data class ProfileNavigation(
    /** Where the posts of the profile and the links of its bio send the reader. */
    val post: PostNavigation,
    /** Opens the editor of the signed-in account's own profile. */
    val onEditProfile: () -> Unit,
    /** Opens the composer for a direct message to the account with this handle. */
    val onMessage: (handle: String) -> Unit,
    /** Opens the composer with a post that starts with this handle. */
    val onMention: (handle: String) -> Unit,
    /** Opens every listen of the account with this id. */
    val onOpenListens: (accountId: String) -> Unit,
    /** Opens the followers or the follows of the account with this id. */
    val onOpenFollowList: (accountId: String, kind: FollowListKind) -> Unit,
    /** Opens the image at this URL full screen, described as given, such as the account's avatar. */
    val onOpenImage: (url: String, description: String) -> Unit = { _, _ -> },
    /** Opens the admin page of the account with this id, for staff; null when the app offers none. */
    val onModerate: ((accountId: String) -> Unit)? = null,
)
