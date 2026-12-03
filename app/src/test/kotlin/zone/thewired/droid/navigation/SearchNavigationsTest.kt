package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.navigation.entries.searchNavigation
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchNavigationsTest {
    private val start = Search("account")
    private val backStack = mutableListOf<NavKey>(start)
    private val navigation = searchNavigation(Navigator(backStack), account = "account")

    @Test
    fun `opens a thread as the account`() {
        navigation.onOpenThread("7")
        assertEquals(listOf(start, Thread(account = "account", postId = "7")), backStack)
    }

    @Test
    fun `opens a profile as the account`() {
        navigation.onOpenProfile("9")
        assertEquals(listOf(start, Profile(account = "account", accountId = "9")), backStack)
    }

    @Test
    fun `opens media as the account`() {
        navigation.onOpenMedia("7", 2)
        assertEquals(listOf(start, Media(account = "account", postId = "7", index = 2)), backStack)
    }

    @Test
    fun `opens the composer for a new post and for a reply`() {
        navigation.onCompose(null)
        navigation.onCompose("7")
        assertEquals(
            listOf(
                start,
                Compose(account = "account", replyToId = null),
                Compose(account = "account", replyToId = "7"),
            ),
            backStack,
        )
    }

    @Test
    fun `opens a hashtag as the account`() {
        navigation.onOpenHashtag("wired")
        assertEquals(listOf(start, Hashtag(account = "account", name = "wired")), backStack)
    }

    @Test
    fun `opens the composer to quote a post`() {
        navigation.onQuote("p1")
        assertEquals(listOf(start, Compose(account = "account", quoteId = "p1")), backStack)
    }

    @Test
    fun `opens who engaged with a post`() {
        navigation.onOpenEngagement("p1", EngagementKind.Boosts)
        assertEquals(
            listOf(start, Engagement(account = "account", postId = "p1", kind = EngagementKind.Boosts)),
            backStack,
        )
    }
}
