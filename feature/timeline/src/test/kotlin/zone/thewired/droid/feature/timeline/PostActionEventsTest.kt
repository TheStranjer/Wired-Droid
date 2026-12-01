package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import kotlin.test.Test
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
        ).forEach { action -> assertNull(action.toNavigationEvent(post)) }
    }
}
