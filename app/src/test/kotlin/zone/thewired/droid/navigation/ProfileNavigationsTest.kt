package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.profile.FollowListKind
import zone.thewired.droid.navigation.entries.profileNavigation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ProfileNavigationsTest {
    private val home = Home("account")
    private val backStack = mutableListOf<NavKey>(home)
    private val navigation = profileNavigation(Navigator(backStack), account = "account")

    @Test
    fun `sends posts where the shared post navigation does`() {
        navigation.post.onOpenThread("7")
        assertEquals(listOf(home, Thread(account = "account", postId = "7")), backStack)
    }

    @Test
    fun `opens the profile editor as the account`() {
        navigation.onEditProfile()
        assertEquals(listOf(home, EditProfile(account = "account")), backStack)
    }

    @Test
    fun `a message opens the composer as a direct message to the handle`() {
        navigation.onMessage("@lain@wired.test")
        val compose = Compose(account = "account", isDirect = true, mention = "@lain@wired.test")
        assertEquals(listOf(home, compose), backStack)
    }

    @Test
    fun `a mention opens the composer with the handle`() {
        navigation.onMention("@lain@wired.test")
        assertEquals(listOf(home, Compose(account = "account", mention = "@lain@wired.test")), backStack)
    }

    @Test
    fun `a count opens the follow list`() {
        navigation.onOpenFollowList("7", FollowListKind.Followers)
        val list = FollowList(account = "account", accountId = "7", kind = FollowListKind.Followers)
        assertEquals(listOf(home, list), backStack)
    }

    @Test
    fun `opens the listens of a profile as the account`() {
        navigation.onOpenListens("9")
        assertEquals(listOf(home, ListenHistory(account = "account", accountId = "9")), backStack)
    }

    @Test
    fun `opening an image pushes the image view`() {
        navigation.onOpenImage("https://x.test/a.png", "Lain")
        assertEquals(listOf(home, ImageView(url = "https://x.test/a.png", description = "Lain")), backStack)
    }

    @Test
    fun `moderate opens the account's admin page`() {
        assertNotNull(navigation.onModerate).invoke("9")
        assertEquals(listOf(home, AdminUserPage(account = "account", userId = "9")), backStack)
    }
}
