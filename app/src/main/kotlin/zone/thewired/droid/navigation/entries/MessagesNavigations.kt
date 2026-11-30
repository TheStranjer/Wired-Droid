package zone.thewired.droid.navigation.entries

import zone.thewired.droid.feature.dms.MessagesNavigation
import zone.thewired.droid.navigation.Chat
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Thread

/** Where the messages read as [account] send the reader: each callback opens a destination through [navigator]. */
internal fun messagesNavigation(
    navigator: Navigator,
    account: String,
): MessagesNavigation =
    MessagesNavigation(
        onOpenThread = { postId -> navigator.open(Thread(account = account, postId = postId)) },
        onOpenChat = { chatId -> navigator.open(Chat(account = account, chatId = chatId)) },
    )
