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
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class NavigatorTest {
    private val key = account("1").key
    private val home = tabRoot(Tab.Home, key)
    private val notifications = tabRoot(Tab.Notifications, key)
    private val first = Thread(account = key.storageKey, postId = "1")
    private val second = Thread(account = key.storageKey, postId = "2")
    private val stacks = Tab.entries.associateWith { mutableListOf(tabRoot(it, key)) }
    private val navigator =
        Navigator(stacks = stacks, selected = mutableStateOf(Tab.Home), menuStart = mutableStateOf(null))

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
    fun `a menu screen does not stay in the tab it was opened over`() {
        navigator.switchTab(Tab.Notifications)
        navigator.openFromMenu(Settings)
        assertTrue(navigator.isMenuOpen)
        navigator.switchTab(Tab.Home)
        navigator.switchTab(Tab.Notifications)
        assertEquals(listOf(notifications), navigator.stack(Tab.Notifications))
        assertFalse(navigator.isMenuOpen)
    }

    @Test
    fun `tapping the tab under a menu screen returns to it as it was left`() =
        runTest {
            val items = heard(Tab.Notifications)
            navigator.switchTab(Tab.Notifications)
            navigator.open(first)
            navigator.openFromMenu(Settings)
            navigator.switchTab(Tab.Notifications)
            assertEquals(listOf(notifications, first), navigator.stack(Tab.Notifications))
            assertEquals(emptyList(), items)
            assertFalse(navigator.isMenuOpen)
        }

    @Test
    fun `switching tabs closes the screens opened from a menu screen`() {
        navigator.switchTab(Tab.Notifications)
        navigator.openFromMenu(Settings)
        navigator.open(AutoScrobbleSettings)
        navigator.switchTab(Tab.Home)
        assertEquals(listOf(notifications), navigator.stack(Tab.Notifications))
    }

    @Test
    fun `going back from a menu screen closes the menu`() {
        navigator.openFromMenu(Settings)
        navigator.back()
        assertEquals(listOf(home), navigator.stack(Tab.Home))
        assertFalse(navigator.isMenuOpen)
    }

    @Test
    fun `going back to a menu screen keeps the menu open`() {
        navigator.openFromMenu(Settings)
        navigator.open(AutoScrobbleSettings)
        navigator.back()
        assertEquals(listOf(home, Settings), navigator.stack(Tab.Home))
        assertTrue(navigator.isMenuOpen)
    }

    @Test
    fun `a second menu screen takes the first one's place`() {
        navigator.open(first)
        navigator.openFromMenu(Settings)
        navigator.openFromMenu(Accounts)
        assertEquals(listOf(home, first, Accounts), navigator.stack(Tab.Home))
        assertTrue(navigator.isMenuOpen)
    }

    @Test
    fun `showing home's first screen closes a menu open over another tab`() {
        navigator.switchTab(Tab.Search)
        navigator.open(first)
        navigator.openFromMenu(Settings)
        navigator.showHomeRoot()
        assertEquals(Tab.Home, navigator.currentTab)
        assertEquals(listOf(tabRoot(Tab.Search, key), first), navigator.stack(Tab.Search))
        assertFalse(navigator.isMenuOpen)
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
