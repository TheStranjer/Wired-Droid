package zone.thewired.droid.navigation.entries

import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.dms.ChatRoute
import zone.thewired.droid.navigation.Chat
import zone.thewired.droid.navigation.Navigator

/**
 * Registers the Chat destination: one chat of `feature/dms`, which opens profiles and hashtags through
 * [navigator]. Its view model comes from Hilt unless a [factory] is given; tests pass a factory of fakes.
 * [accountHandle] is the active account's handle.
 */
internal fun EntryProviderScope<NavKey>.chatEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
    accountHandle: String?,
) {
    entry<Chat> { key ->
        ChatRoute(
            account = key.account,
            chatId = key.chatId,
            navigation = chatNavigation(navigator, key.account),
            onBack = navigator::back,
            accountHandle = accountHandle,
            viewModelFactory = factory,
        )
    }
}
