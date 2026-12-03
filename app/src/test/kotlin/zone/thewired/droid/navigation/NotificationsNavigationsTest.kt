package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.navigation.entries.notificationsNavigation
import kotlin.test.Test
import kotlin.test.assertEquals

class NotificationsNavigationsTest {
    private val home = Home("account")
    private val backStack = mutableListOf<NavKey>(home)
    private val navigation = notificationsNavigation(Navigator(backStack), account = "account")

    @Test
    fun `opens the composer as a reply`() {
        navigation.onReply("7")
        assertEquals(listOf(home, Compose(account = "account", replyToId = "7")), backStack)
    }

    @Test
    fun `opens the composer to quote a post`() {
        navigation.onQuote("p1")
        assertEquals(listOf(home, Compose(account = "account", quoteId = "p1")), backStack)
    }

    @Test
    fun `opens who engaged with a post`() {
        navigation.onOpenEngagement("p1", EngagementKind.Boosts)
        assertEquals(
            listOf(home, Engagement(account = "account", postId = "p1", kind = EngagementKind.Boosts)),
            backStack,
        )
    }
}
