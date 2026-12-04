package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.profile.EditProfileRoute
import zone.thewired.droid.navigation.EditProfile
import zone.thewired.droid.navigation.Navigator

/**
 * Registers the EditProfile destination: the editor of an account's own profile of `feature/profile`.
 * It goes back through [navigator] once the profile was saved or the reader cancels. Its view model
 * comes from Hilt unless a [factory] is given; tests pass a factory of fakes.
 * [accountHandle] is the active account's handle.
 */
internal fun EntryProviderScope<NavKey>.editProfileEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
    accountHandle: String?,
) {
    entry<EditProfile> { key ->
        val title = stringResource(R.string.edit_profile_title)
        EditProfileRoute(
            account = key.account,
            onDone = navigator::back,
            accountHandle = accountHandle,
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
