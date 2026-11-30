package zone.thewired.droid.navigation.entries

import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.dms.ChatRoute
import zone.thewired.droid.navigation.Chat

/**
 * Registers the Chat destination: one chat of `feature/dms`. Its view model comes from Hilt unless a
 * [factory] is given; tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.chatEntry(factory: ViewModelProvider.Factory?) {
    entry<Chat> { key ->
        ChatRoute(account = key.account, chatId = key.chatId, viewModelFactory = factory)
    }
}
