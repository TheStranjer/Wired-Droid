package zone.thewired.droid.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.TestDoubles.account
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

@OptIn(ExperimentalCoroutinesApi::class)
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

    /** What [tab]'s reselections emit from now on. */
    private fun TestScope.heard(tab: Tab): List<Unit> {
        val items = mutableListOf<Unit>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            navigator.reselections(tab).collect { items += it }
        }
        return items
    }

    @Test
    fun `tapping the shown tab on a pushed screen goes back to its first screen`() =
        runTest {
            val items = heard(Tab.Notifications)
            navigator.switchTab(Tab.Notifications)
            navigator.open(first)
            navigator.open(second)
            navigator.switchTab(Tab.Notifications)
            assertEquals(listOf(notifications), navigator.stack(Tab.Notifications))
            assertEquals(emptyList(), items)
        }

    @Test
    fun `tapping the shown tab on its first screen asks its list to go to the top`() =
        runTest {
            val homeItems = heard(Tab.Home)
            val searchItems = heard(Tab.Search)
            navigator.switchTab(Tab.Home)
            assertEquals(listOf(Unit), homeItems)
            assertEquals(emptyList(), searchItems)
        }

    @Test
    fun `switching to another tab asks nothing`() =
        runTest {
            val homeItems = heard(Tab.Home)
            val searchItems = heard(Tab.Search)
            navigator.switchTab(Tab.Search)
            navigator.switchTab(Tab.Home)
            assertEquals(emptyList(), homeItems)
            assertEquals(emptyList(), searchItems)
        }

    @Test
    fun `gives the same flow for a tab every time`() {
        assertSame(navigator.reselections(Tab.Me), navigator.reselections(Tab.Me))
    }

    @Test
    fun `switching to a tab without a stack is ignored`() {
        val single = Navigator(mutableListOf(home))
        single.switchTab(Tab.Search)
        assertEquals(Tab.Home, single.currentTab)
    }

    @Test
    fun `showing home's first screen closes what was above it and keeps the other tabs`() {
        navigator.open(first)
        navigator.switchTab(Tab.Search)
        navigator.open(second)
        navigator.showHomeRoot()
        assertEquals(Tab.Home, navigator.currentTab)
        assertEquals(listOf(home), navigator.stack(Tab.Home))
        assertEquals(listOf(tabRoot(Tab.Search, key), second), navigator.stack(Tab.Search))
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
