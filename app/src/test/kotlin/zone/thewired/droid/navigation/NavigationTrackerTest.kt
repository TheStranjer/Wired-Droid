package zone.thewired.droid.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

/** How the tracker puts the navigation and the screens' work together. */
class NavigationTrackerTest {
    private val tracker = NavigationTracker()
    private val home = Home("a")
    private val composer = Compose("a")
    private val stacks =
        mapOf(
            Tab.Home to listOf(home),
            Tab.Notifications to listOf(Notifications("a"), composer),
        )

    private val isInTheMiddle: Boolean get() = tracker.snapshot.value.isInTheMiddle()

    @Test
    fun `is in the middle until the navigation is shown`() {
        assertEquals(true, isInTheMiddle)
        tracker.navigated(selectedTab = Tab.Home, stacks = stacks)
        assertEquals(false, isInTheMiddle)
    }

    @Test
    fun `unsent text in another tab's back stack counts`() {
        tracker.navigated(selectedTab = Tab.Home, stacks = stacks)
        tracker.report(tab = Tab.Notifications, key = composer, isSendInFlight = false, hasUnsentText = true)
        assertEquals(true, tracker.snapshot.value.hasUnsentText)
        assertEquals(true, isInTheMiddle)
    }

    @Test
    fun `a composer with only its prefill does not count`() {
        tracker.navigated(selectedTab = Tab.Home, stacks = stacks)
        tracker.report(tab = Tab.Notifications, key = composer, isSendInFlight = false, hasUnsentText = false)
        assertEquals(false, isInTheMiddle)
    }

    @Test
    fun `a send in flight counts until it ends`() {
        tracker.navigated(selectedTab = Tab.Home, stacks = stacks)
        tracker.report(tab = Tab.Notifications, key = composer, isSendInFlight = true)
        assertEquals(true, tracker.snapshot.value.isSendInFlight)
        assertEquals(true, isInTheMiddle)
        tracker.report(tab = Tab.Notifications, key = composer, isSendInFlight = false)
        assertEquals(false, isInTheMiddle)
    }

    @Test
    fun `a popped screen no longer counts`() {
        tracker.navigated(selectedTab = Tab.Home, stacks = stacks)
        tracker.report(tab = Tab.Notifications, key = composer, isSendInFlight = true, hasUnsentText = true)
        tracker.navigated(selectedTab = Tab.Home, stacks = mapOf(Tab.Home to listOf(home)))
        assertEquals(false, isInTheMiddle)
    }

    @Test
    fun `work reported before the navigation is counts once it is`() {
        tracker.report(tab = Tab.Notifications, key = composer, isSendInFlight = false, hasUnsentText = true)
        assertEquals(false, tracker.snapshot.value.hasUnsentText)
        tracker.navigated(selectedTab = Tab.Home, stacks = stacks)
        assertEquals(true, tracker.snapshot.value.hasUnsentText)
    }

    @Test
    fun `follows overlays`() {
        tracker.navigated(selectedTab = Tab.Home, stacks = stacks)
        tracker.overlaysChanged(isAnyOpen = true)
        assertEquals(true, isInTheMiddle)
        tracker.overlaysChanged(isAnyOpen = false)
        assertEquals(false, isInTheMiddle)
    }
}
