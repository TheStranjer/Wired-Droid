package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.navigation.entries.chatNavigation
import zone.thewired.droid.navigation.entries.messagesNavigation
import kotlin.test.Test
import kotlin.test.assertEquals

class MessagesNavigationsTest {
    private val messages = DirectMessages("account")
    private val backStack = mutableListOf<NavKey>(messages)
    private val navigation = messagesNavigation(Navigator(backStack), account = "account")

    @Test
    fun `opens a thread as the account`() {
        navigation.onOpenThread("7")
        assertEquals(listOf(messages, Thread(account = "account", postId = "7")), backStack)
    }

    @Test
    fun `opens a chat as the account`() {
        navigation.onOpenChat("c1")
        assertEquals(listOf(messages, Chat(account = "account", chatId = "c1")), backStack)
    }

    @Test
    fun `a new message opens the composer as a direct message`() {
        navigation.onNewMessage()
        assertEquals(listOf(messages, Compose(account = "account", isDirect = true)), backStack)
    }

    @Test
    fun `opens a profile from a chat as the account`() {
        chatNavigation(Navigator(backStack), account = "account").onOpenProfile("9")
        assertEquals(listOf(messages, Profile(account = "account", accountId = "9")), backStack)
    }

    @Test
    fun `opens a hashtag from a chat as the account`() {
        chatNavigation(Navigator(backStack), account = "account").onOpenHashtag("wired")
        assertEquals(listOf(messages, Hashtag(account = "account", name = "wired")), backStack)
    }
}
