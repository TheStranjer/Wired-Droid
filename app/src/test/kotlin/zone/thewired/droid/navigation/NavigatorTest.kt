package zone.thewired.droid.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.TestDoubles.account
import kotlin.test.Test
import kotlin.test.assertEquals

class NavigatorTest {
    private val key = account("1").key
    private val home = tabRoot(Tab.Home, key)
    private val notifications = tabRoot(Tab.Notifications, key)
    private val first = Thread(account = key.storageKey, postId = "1")
    private val second = Thread(account = key.storageKey, postId = "2")
    private val stacks = Tab.entries.associateWith { mutableListOf(tabRoot(it, key)) }
    private val navigator = Navigator(stacks = stacks, selected = mutableStateOf(Tab.Home))

    @Test
    fun `opening a screen puts it on top of the shown tab`() {
        navigator.switchTab(Tab.Search)
        navigator.open(first)
        assertEquals(listOf(tabRoot(Tab.Search, key), first), navigator.stack(Tab.Search))
        assertEquals(listOf(home), navigator.stack(Tab.Home))
    }

    @Test
    fun `switching tabs keeps each tab's screens`() {
        navigator.open(first)
        navigator.switchTab(Tab.Notifications)
        navigator.open(second)
        navigator.switchTab(Tab.Home)
        assertEquals(listOf(home, first), navigator.shown)
        navigator.switchTab(Tab.Notifications)
        assertEquals(listOf(home, first, notifications, second), navigator.shown)
    }

    @Test
    fun `going back pops within the tab`() {
        navigator.switchTab(Tab.Notifications)
        navigator.open(second)
        navigator.back()
        assertEquals(Tab.Notifications, navigator.currentTab)
        assertEquals(listOf(home, notifications), navigator.shown)
    }

    @Test
    fun `going back from a tab's first screen shows home as it was left`() {
        navigator.open(first)
        navigator.switchTab(Tab.Search)
        navigator.back()
        assertEquals(Tab.Home, navigator.currentTab)
        assertEquals(listOf(home, first), navigator.shown)
    }

    @Test
    fun `going back never removes home's first screen`() {
        navigator.back()
        assertEquals(listOf(home), navigator.shown)
    }

    @Test
    fun `switching to a tab without a stack is ignored`() {
        val single = Navigator(mutableListOf(home))
        single.switchTab(Tab.Search)
        assertEquals(Tab.Home, single.currentTab)
    }

    @Test
    fun `the single-stack navigator works as before`() {
        val backStack = mutableListOf<NavKey>(home)
        val single = Navigator(backStack)
        single.open(Settings)
        assertEquals(listOf(home, Settings), backStack)
        single.back()
        assertEquals(listOf(home), backStack)
    }
}
