package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.compose.DraftTarget
import zone.thewired.droid.navigation.entries.resumeDraft
import kotlin.test.Test
import kotlin.test.assertEquals

class DraftsNavigationsTest {
    private val home = Home("account")

    @Test
    fun `resuming a draft replaces the list and its composer`() {
        val backStack = mutableListOf<NavKey>(home, Compose("account"), Drafts("account"))
        resumeDraft(Navigator(backStack), "account", DraftTarget(replyToId = "7", quoteId = null))
        assertEquals(listOf(home, Compose(account = "account", replyToId = "7")), backStack)
    }

    @Test
    fun `resuming a quote draft opens a quote`() {
        val backStack = mutableListOf<NavKey>(home, Compose("account"), Drafts("account"))
        resumeDraft(Navigator(backStack), "account", DraftTarget(replyToId = null, quoteId = "q1"))
        assertEquals(listOf(home, Compose(account = "account", quoteId = "q1")), backStack)
    }

    @Test
    fun `resuming from a list opened at the root keeps the root`() {
        val backStack = mutableListOf<NavKey>(home, Drafts("account"))
        resumeDraft(Navigator(backStack), "account", DraftTarget(replyToId = null, quoteId = null))
        assertEquals(listOf(home, Compose(account = "account")), backStack)
    }
}
