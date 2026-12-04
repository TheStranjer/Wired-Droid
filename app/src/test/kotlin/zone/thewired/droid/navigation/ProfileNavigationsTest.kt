package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.navigation.entries.profileNavigation
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
