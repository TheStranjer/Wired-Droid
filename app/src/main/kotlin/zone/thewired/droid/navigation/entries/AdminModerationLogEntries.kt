package zone.thewired.droid.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.admin.log.ModerationLogRoute
import zone.thewired.droid.navigation.AdminModerationLog
import zone.thewired.droid.navigation.Navigator

/** Registers the moderation log screen. */
internal fun EntryProviderScope<NavKey>.moderationLogEntries(
    navigator: Navigator,
    handle: String?,
    factories: AdminFactories,
) {
    entry<AdminModerationLog> { key ->
        ModerationLogRoute(
            account = key.account,
            handle = handle,
            onBack = navigator::back,
            viewModelFactory = factories.moderationLog,
        )
    }
}
