package zone.thewired.droid.navigation.entries

import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.settings.filters.FilterEditorRoute
import zone.thewired.droid.feature.settings.filters.FiltersRoute
import zone.thewired.droid.navigation.FilterEditor
import zone.thewired.droid.navigation.Filters
import zone.thewired.droid.navigation.Navigator

/**
 * Registers the Filters destination: the content filters of an account, from `feature/settings`. The editor opens
 * through [navigator]; [handle] is the active account's handle, for the header. Hilt builds the view model unless a
 * [factory] is given; tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.filtersEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
    handle: String?,
) {
    entry<Filters> { key ->
        FiltersRoute(
            account = key.account,
            onBack = navigator::back,
            onAdd = { navigator.open(FilterEditor(account = key.account)) },
            onEdit = { id -> navigator.open(FilterEditor(account = key.account, filterId = id)) },
            viewModelFactory = factory,
            handle = handle,
        )
    }
}

/** Registers the FilterEditor destination; it goes back through [navigator] once saved or cancelled. */
internal fun EntryProviderScope<NavKey>.filterEditorEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<FilterEditor> { key ->
        FilterEditorRoute(
            account = key.account,
            filterId = key.filterId,
            onDone = navigator::back,
            viewModelFactory = factory,
        )
    }
}
