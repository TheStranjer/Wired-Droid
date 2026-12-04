package zone.thewired.droid.navigation.entries

import zone.thewired.droid.feature.profile.ProfileNavigation
import zone.thewired.droid.navigation.EditProfile
import zone.thewired.droid.navigation.ListenHistory
import zone.thewired.droid.navigation.Navigator

/**
 * Where a profile read as [account] sends the reader: the shared post destinations, the profile editor and
 * the listen history.
 */
internal fun profileNavigation(
    navigator: Navigator,
    account: String,
): ProfileNavigation =
    ProfileNavigation(
        post = postNavigation(navigator, account),
        onEditProfile = { navigator.open(EditProfile(account = account)) },
        onOpenListens = { accountId -> navigator.open(ListenHistory(account = account, accountId = accountId)) },
    )
