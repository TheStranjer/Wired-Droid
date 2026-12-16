package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.feature.profile.FollowListKind
import kotlin.test.Test
import kotlin.test.assertEquals

/** The rule for "in the middle of something", case by case. */
class NavigationSnapshotTest {
    private val account = "a"

    private val atHome =
        NavigationSnapshot(
            selectedTab = Tab.Home,
            stacks = mapOf(Tab.Home to listOf(Home(account))),
            isDialogOpen = false,
            hasUnsentText = false,
            isSendInFlight = false,
        )

    /** This snapshot with [key] pushed on Home. */
    private fun NavigationSnapshot.pushed(key: NavKey): NavigationSnapshot =
        copy(stacks = mapOf(Tab.Home to listOf(Home(account), key)))

    @Test
    fun `the Home root alone is not in the middle`() {
        assertEquals(false, atHome.isInTheMiddle())
    }

    @Test
    fun `every pushed destination is in the middle`() {
        val destinations =
            listOf(
                Thread(account, "1"),
                Profile(account, "1"),
                Media(account, "1", 0),
                Hashtag(account, "wired"),
                Engagement(account, "1", EngagementKind.entries.first()),
                ListenHistory(account, "1"),
                FollowList(account, "1", FollowListKind.entries.first()),
                Compose(account),
                Scrobble(account),
                EditProfile(account),
                Settings,
                Accounts,
                AutoScrobbleSettings,
                Filters(account),
                FilterEditor(account),
                Lists(account),
                ListMembers(account, "1", "friends"),
                Bookmarks(account),
                FollowRequests(account),
                Chat(account, "1"),
                Drafts(account),
                SignIn,
                SignInAgain("https://example.social"),
            )
        assertEquals(emptyList(), destinations.filterNot { atHome.pushed(it).isInTheMiddle() })
    }

    @Test
    fun `every other tab is in the middle`() {
        val others = Tab.entries - Tab.Home
        assertEquals(emptyList(), others.filterNot { atHome.copy(selectedTab = it).isInTheMiddle() })
    }

    @Test
    fun `a Home stack that does not start the app at Home is in the middle`() {
        assertEquals(true, atHome.copy(stacks = emptyMap()).isInTheMiddle())
        assertEquals(true, atHome.copy(stacks = mapOf(Tab.Home to listOf(SignIn))).isInTheMiddle())
    }

    @Test
    fun `an open dialog is in the middle`() {
        assertEquals(true, atHome.copy(isDialogOpen = true).isInTheMiddle())
    }

    @Test
    fun `unsent text is in the middle`() {
        assertEquals(true, atHome.copy(hasUnsentText = true).isInTheMiddle())
    }

    @Test
    fun `a send in flight is in the middle`() {
        assertEquals(true, atHome.copy(isSendInFlight = true).isInTheMiddle())
    }

    @Test
    fun `shows media when the viewer tops the selected tab`() {
        assertEquals(true, atHome.pushed(Media(account, "1", 0)).isShowingMedia())
    }

    @Test
    fun `shows media when a single image tops the selected tab`() {
        assertEquals(true, atHome.pushed(ImageView("https://x.test/a.png", "Lain")).isShowingMedia())
    }

    @Test
    fun `shows no media at the Home root`() {
        assertEquals(false, atHome.isShowingMedia())
    }

    @Test
    fun `shows no media when another tab is selected`() {
        val elsewhere = atHome.pushed(Media(account, "1", 0)).copy(selectedTab = Tab.Notifications)
        assertEquals(false, elsewhere.isShowingMedia())
    }
}
