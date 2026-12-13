package zone.thewired.droid.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.admin.announcements.AnnouncementEditorRoute
import zone.thewired.droid.feature.admin.announcements.AnnouncementsRoute
import zone.thewired.droid.navigation.AdminAnnouncementPage
import zone.thewired.droid.navigation.AdminAnnouncements
import zone.thewired.droid.navigation.Navigator

/** Registers the announcement screens: the list and the editor. */
internal fun EntryProviderScope<NavKey>.announcementEntries(
    navigator: Navigator,
    handle: String?,
    factories: AdminFactories,
) {
    entry<AdminAnnouncements> { key ->
        AnnouncementsRoute(
            account = key.account,
            handle = handle,
            onBack = navigator::back,
            onEdit = { id -> navigator.open(AdminAnnouncementPage(account = key.account, announcementId = id)) },
            viewModelFactory = factories.announcements,
        )
    }
    entry<AdminAnnouncementPage> { key ->
        AnnouncementEditorRoute(
            account = key.account,
            announcementId = key.announcementId,
            handle = handle,
            onDone = navigator::back,
            viewModelFactory = factories.announcement,
        )
    }
}
