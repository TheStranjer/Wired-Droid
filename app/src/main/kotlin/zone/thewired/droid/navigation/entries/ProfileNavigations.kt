package zone.thewired.droid.navigation.entries

import zone.thewired.droid.feature.profile.ProfileNavigation
import zone.thewired.droid.navigation.AdminUserPage
import zone.thewired.droid.navigation.Compose
import zone.thewired.droid.navigation.EditProfile
import zone.thewired.droid.navigation.FollowList
import zone.thewired.droid.navigation.ImageView
import zone.thewired.droid.navigation.ListenHistory
import zone.thewired.droid.navigation.Navigator

/**
 * Where a profile read as [account] sends the reader: the shared post destinations, the profile editor, the
 * composer for a direct message or a mention, the listen history, the follow lists and the account's admin
 * page, for staff.
 */
internal fun profileNavigation(
    navigator: Navigator,
    account: String,
): ProfileNavigation =
    ProfileNavigation(
        post = postNavigation(navigator, account),
        onEditProfile = { navigator.open(EditProfile(account = account)) },
        onMessage = { handle -> navigator.open(Compose(account = account, isDirect = true, mention = handle)) },
        onMention = { handle -> navigator.open(Compose(account = account, mention = handle)) },
        onOpenListens = { accountId -> navigator.open(ListenHistory(account = account, accountId = accountId)) },
        onOpenFollowList = { id, kind -> navigator.open(FollowList(account = account, accountId = id, kind = kind)) },
        onOpenImage = { url, description -> navigator.open(ImageView(url = url, description = description)) },
        onModerate = { accountId -> navigator.open(AdminUserPage(account = account, userId = accountId)) },
    )
