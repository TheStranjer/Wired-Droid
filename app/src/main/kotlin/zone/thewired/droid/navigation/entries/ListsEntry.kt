package zone.thewired.droid.navigation.entries

import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.lists.ListMembersRoute
import zone.thewired.droid.feature.lists.ListsRoute
import zone.thewired.droid.navigation.ListMembers
import zone.thewired.droid.navigation.Lists
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Profile

/**
 * Registers the Lists destination: the reader's lists from `feature/lists`, whose members open through [navigator];
 * [handle] is the active account's handle, for the header. Hilt builds the view model unless a [factory] is given.
 */
internal fun EntryProviderScope<NavKey>.listsEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
    handle: String?,
) {
    entry<Lists> { key ->
        ListsRoute(
            account = key.account,
            onBack = navigator::back,
            onOpen = { list ->
                navigator.open(ListMembers(account = key.account, listId = list.id, title = list.title))
            },
            viewModelFactory = factory,
            handle = handle,
        )
    }
}

/** Registers the ListMembers destination; profiles open through [navigator]. */
internal fun EntryProviderScope<NavKey>.listMembersEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<ListMembers> { key ->
        ListMembersRoute(
            account = key.account,
            listId = key.listId,
            title = key.title,
            onBack = navigator::back,
            onOpenProfile = { id -> navigator.open(Profile(account = key.account, accountId = id)) },
            viewModelFactory = factory,
        )
    }
}
