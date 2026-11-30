package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.dms.MessagesRoute
import zone.thewired.droid.navigation.DirectMessages
import zone.thewired.droid.navigation.Navigator

/**
 * Registers the DirectMessages destination: the conversations and chats of `feature/dms`, which open
 * threads and chats through [navigator]. Its view model comes from Hilt unless a [factory] is given;
 * tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.directMessagesEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<DirectMessages> { key ->
        val title = stringResource(R.string.messages_title)
        MessagesRoute(
            account = key.account,
            navigation = messagesNavigation(navigator, key.account),
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
