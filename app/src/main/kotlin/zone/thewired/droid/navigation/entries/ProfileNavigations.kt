package zone.thewired.droid.navigation.entries

import zone.thewired.droid.feature.profile.ProfileNavigation
import zone.thewired.droid.navigation.Compose
import zone.thewired.droid.navigation.EditProfile
import zone.thewired.droid.navigation.Engagement
import zone.thewired.droid.navigation.Hashtag
import zone.thewired.droid.navigation.Media
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Profile
import zone.thewired.droid.navigation.Thread

/** Where a profile read as [account] sends the reader: each callback opens a destination through [navigator]. */
internal fun profileNavigation(
    navigator: Navigator,
    account: String,
): ProfileNavigation =
    ProfileNavigation(
        onOpenThread = { postId -> navigator.open(Thread(account = account, postId = postId)) },
        onOpenProfile = { accountId -> navigator.open(Profile(account = account, accountId = accountId)) },
        onOpenMedia = { postId, index -> navigator.open(Media(account = account, postId = postId, index = index)) },
        onCompose = { replyToId -> navigator.open(Compose(account = account, replyToId = replyToId)) },
        onQuote = { postId -> navigator.open(Compose(account = account, quoteId = postId)) },
        onOpenEngagement = { postId, kind ->
            navigator.open(Engagement(account = account, postId = postId, kind = kind))
        },
        onOpenHashtag = { name -> navigator.open(Hashtag(account = account, name = name)) },
        onEditProfile = { navigator.open(EditProfile(account = account)) },
    )
