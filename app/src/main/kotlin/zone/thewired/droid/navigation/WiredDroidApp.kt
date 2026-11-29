package zone.thewired.droid.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.navigation.entries.composeEntry
import zone.thewired.droid.navigation.entries.directMessagesEntry
import zone.thewired.droid.navigation.entries.homeEntry
import zone.thewired.droid.navigation.entries.mediaEntry
import zone.thewired.droid.navigation.entries.notificationsEntry
import zone.thewired.droid.navigation.entries.profileEntry
import zone.thewired.droid.navigation.entries.searchEntry
import zone.thewired.droid.navigation.entries.settingsEntry
import zone.thewired.droid.navigation.entries.signInEntry
import zone.thewired.droid.navigation.entries.threadEntry
import zone.thewired.droid.shell.AccountActions
import zone.thewired.droid.shell.ShellScaffold
import zone.thewired.droid.shell.ShellUiState

/**
 * The app's navigation (decision 8): one Navigation 3 back stack inside the shell's chrome.
 * It starts at the active account's [Home], or at [SignIn] without one, and starts over
 * whenever the active account changes. While [ShellUiState.isLoading] it shows only the background.
 * [settingsViewModelFactory] builds the settings view model when it is not null; Hilt does otherwise.
 */
@Composable
fun WiredDroidApp(
    state: ShellUiState,
    onSwitchAccount: (AccountKey) -> Unit,
    onSignOut: (AccountKey) -> Unit,
    modifier: Modifier = Modifier,
    settingsViewModelFactory: ViewModelProvider.Factory? = null,
) {
    if (state.isLoading) {
        Box(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background))
    } else {
        val start: NavKey = state.active?.let { Home(it.key.storageKey) } ?: SignIn
        key(start) {
            ShellNavigation(
                state = state,
                start = start,
                actions = AccountActions(onSwitchAccount = onSwitchAccount, onSignOut = onSignOut),
                settingsViewModelFactory = settingsViewModelFactory,
                modifier = modifier,
            )
        }
    }
}

/** The back stack that begins at [start], displayed inside the shell's chrome. */
@Composable
private fun ShellNavigation(
    state: ShellUiState,
    start: NavKey,
    actions: AccountActions,
    settingsViewModelFactory: ViewModelProvider.Factory?,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberNavBackStack(start)
    val navigator = remember(backStack) { Navigator(backStack) }
    ShellScaffold(
        state = state,
        navigator = navigator,
        currentKey = backStack.lastOrNull() ?: start,
        actions = actions,
        modifier = modifier,
    ) {
        NavDisplay(
            backStack = backStack,
            onBack = navigator::back,
            entryDecorators =
                listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
            entryProvider =
                entryProvider<NavKey> {
                    signInEntry(navigator)
                    homeEntry(navigator)
                    notificationsEntry(navigator)
                    searchEntry(navigator)
                    directMessagesEntry(navigator)
                    profileEntry(navigator)
                    threadEntry(navigator)
                    composeEntry(navigator)
                    settingsEntry(navigator, settingsViewModelFactory)
                    mediaEntry(navigator)
                },
        )
    }
}
