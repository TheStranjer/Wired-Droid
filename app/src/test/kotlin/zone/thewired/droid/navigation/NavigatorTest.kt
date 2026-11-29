package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals

class NavigatorTest {
    private val home = Home("account")
    private val backStack = mutableListOf<NavKey>(home)
    private val navigator = Navigator(backStack)

    @Test
    fun `opening a screen puts it on top`() {
        navigator.open(Settings)
        navigator.open(Compose(account = "account", replyToId = "9"))
        assertEquals(listOf(home, Settings, Compose("account", "9")), backStack)
    }

    @Test
    fun `going back removes the top screen`() {
        navigator.open(Settings)
        navigator.back()
        assertEquals(listOf<NavKey>(home), backStack)
    }

    @Test
    fun `going back never removes the root`() {
        navigator.back()
        assertEquals(listOf<NavKey>(home), backStack)
    }

    @Test
    fun `switching tabs replaces everything above the root`() {
        navigator.open(Thread(account = "account", postId = "1"))
        navigator.open(Settings)
        navigator.switchTab(Search("account"))
        assertEquals(listOf(home, Search("account")), backStack)
    }

    @Test
    fun `switching to the root's own tab leaves only the root`() {
        navigator.open(Search("account"))
        navigator.switchTab(home)
        assertEquals(listOf<NavKey>(home), backStack)
    }

    @Test
    fun `switching tabs on an empty stack starts it`() {
        backStack.clear()
        navigator.switchTab(Notifications("account"))
        assertEquals(listOf<NavKey>(Notifications("account")), backStack)
    }
}
