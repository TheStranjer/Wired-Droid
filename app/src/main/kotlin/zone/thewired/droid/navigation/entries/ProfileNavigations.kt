package zone.thewired.droid.navigation.entries

import zone.thewired.droid.feature.profile.ProfileNavigation
import zone.thewired.droid.navigation.EditProfile
import zone.thewired.droid.navigation.Navigator

/** Where a profile read as [account] sends the reader: the shared post destinations and the profile editor. */
internal fun profileNavigation(
    navigator: Navigator,
    account: String,
): ProfileNavigation =
    ProfileNavigation(
        post = postNavigation(navigator, account),
        onEditProfile = { navigator.open(EditProfile(account = account)) },
    )
