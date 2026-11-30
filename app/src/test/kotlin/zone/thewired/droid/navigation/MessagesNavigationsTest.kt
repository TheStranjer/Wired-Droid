package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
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
}
