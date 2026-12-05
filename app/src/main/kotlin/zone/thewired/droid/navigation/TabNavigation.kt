package zone.thewired.droid.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import kotlinx.coroutines.flow.Flow
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.ui.list.LocalTabReselections

/** A navigator over one back stack per tab of [account], each kept across configuration changes and process death. */
@Composable
fun rememberTabNavigator(account: AccountKey): Navigator {
    val stacks = Tab.entries.associateWith { tab -> rememberNavBackStack(tabRoot(tab, account)) }
    val selected = rememberSaveable { mutableStateOf(Tab.Home) }
    val menuStart = rememberSaveable { mutableStateOf<Int?>(null) }
    return remember(stacks, selected, menuStart) {
        Navigator(stacks = stacks, selected = selected, menuStart = menuStart)
    }
}

/** A navigator over the single back stack of the sign-in flow. */
@Composable
fun rememberSignInNavigator(): Navigator {
    val stack = rememberNavBackStack(SignIn)
    return remember(stack) { Navigator(stack) }
}

/**
 * The entries [navigator] shows: every tab's back stack is decorated on each composition, so a hidden
 * tab keeps its screens' state and view models; only Home's and the selected tab's are returned.
 * Each entry's content key is prefixed with its tab, so the same screen open in two tabs keeps two
 * states and two view models. Each entry hears its tab's reselections through [LocalTabReselections].
 */
@Composable
fun rememberShownEntries(
    navigator: Navigator,
    entryProvider: (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
    val byTab =
        navigator.tabs.associateWith { tab ->
            rememberDecoratedNavEntries(
                backStack = navigator.stack(tab),
                entryDecorators =
                    listOf(
                        rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                        rememberViewModelStoreNavEntryDecorator<NavKey>(),
                    ),
                entryProvider = { key ->
                    entryProvider(key).inTab(tab = tab, key = key, reselections = navigator.reselections(tab))
                },
            )
        }
    return navigator.visibleTabs.flatMap { byTab.getValue(it) }
}

/**
 * This entry with its content key prefixed by [tab]'s name and the tab's [reselections] provided to its
 * content; [key] is the entry's key.
 */
private fun NavEntry<NavKey>.inTab(
    tab: Tab,
    key: NavKey,
    reselections: Flow<Unit>,
): NavEntry<NavKey> {
    val entry = this
    return NavEntry(key = key, contentKey = "${tab.name}:$contentKey", metadata = metadata) {
        CompositionLocalProvider(LocalTabReselections provides reselections) { entry.Content() }
    }
}
