package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.navigation.entries.timelineNavigation
import kotlin.test.Test
import kotlin.test.assertEquals

class TimelineNavigationsTest {
    private val home = Home("account")
    private val backStack = mutableListOf<NavKey>(home)
    private val navigation = timelineNavigation(Navigator(backStack), account = "account")

    @Test
    fun `opens the composer for a new post`() {
        navigation.onCompose()
        assertEquals(listOf(home, Compose(account = "account")), backStack)
    }

    @Test
    fun `opens the scrobble form as the account`() {
        navigation.onScrobble()
        assertEquals(listOf(home, Scrobble(account = "account")), backStack)
    }

    @Test
    fun `opens list management`() {
        navigation.onOpenLists?.invoke()
        assertEquals(listOf(home, Lists(account = "account")), backStack)
    }

    @Test
    fun `sends posts where the shared post navigation does`() {
        navigation.post.onOpenThread("7")
        assertEquals(listOf(home, Thread(account = "account", postId = "7")), backStack)
    }
}
