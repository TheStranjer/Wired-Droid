package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostMenuAction
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PostActionEventsTest {
    private val post = SampleData.post("1")

    @Test
    fun `changes of a post are no navigation`() {
        listOf(
            PostAction.ToggleBoost,
            PostAction.ToggleFavourite,
            PostAction.ToggleBookmark,
            PostAction.ToggleReaction(emoji = "👍", url = null),
            PostAction.Vote(choices = listOf(0)),
            PostMenuAction.Delete,
        ).forEach { action -> assertNull(action.toNavigationEvent(post)) }
    }

    @Test
    fun `links are answered elsewhere`() {
        assertNull(PostAction.OpenLink(RichLink.Url(url = "https://x.example/p")).toNavigationEvent(post))
    }

    @Test
    fun `opening the quoted post opens its thread`() {
        assertEquals(
            TimelineEvent.OpenThread(postId = "q1"),
            PostAction.OpenQuoted(postId = "q1").toNavigationEvent(post),
        )
    }

    @Test
    fun `quoting a post starts a quote of it`() {
        assertEquals(
            TimelineEvent.Quote(postId = "1"),
            PostAction.Quote.toNavigationEvent(SampleData.post("1")),
        )
    }

    @Test
    fun `asking who engaged with a post opens that list`() {
        assertEquals(
            TimelineEvent.OpenEngagement(postId = "1", kind = EngagementKind.Reactions),
            PostAction.OpenEngagement(EngagementKind.Reactions).toNavigationEvent(post),
        )
    }
}
