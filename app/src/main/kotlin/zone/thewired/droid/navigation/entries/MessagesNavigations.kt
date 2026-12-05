package zone.thewired.droid.navigation.entries

import zone.thewired.droid.feature.dms.ChatNavigation
import zone.thewired.droid.feature.dms.MessagesNavigation
import zone.thewired.droid.navigation.Chat
import zone.thewired.droid.navigation.Compose
import zone.thewired.droid.navigation.Hashtag
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Profile
import zone.thewired.droid.navigation.Thread

/** Where the messages read as [account] send the reader: each callback opens a destination through [navigator]. */
internal fun messagesNavigation(
    navigator: Navigator,
    account: String,
): MessagesNavigation =
    MessagesNavigation(
        onOpenThread = { postId -> navigator.open(Thread(account = account, postId = postId)) },
        onOpenChat = { chatId -> navigator.open(Chat(account = account, chatId = chatId)) },
        onNewMessage = { navigator.open(Compose(account = account, isDirect = true)) },
    )

/** Where a chat read as [account] sends the reader: each callback opens a destination through [navigator]. */
internal fun chatNavigation(
    navigator: Navigator,
    account: String,
): ChatNavigation =
    ChatNavigation(
        onOpenProfile = { accountId -> navigator.open(Profile(account = account, accountId = accountId)) },
        onOpenHashtag = { name -> navigator.open(Hashtag(account = account, name = name)) },
    )
