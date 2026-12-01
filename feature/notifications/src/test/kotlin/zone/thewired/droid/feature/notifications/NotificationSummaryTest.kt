package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.NotificationType
import kotlin.test.Test
import kotlin.test.assertEquals

class NotificationSummaryTest {
    @Test
    fun `puts a glyph in front of every type`() {
        val glyphs =
            NotificationType.entries.associateWith { type ->
                NotificationFixtures.notification(type, reaction = NotificationFixtures.reaction()).glyph()
            }
        assertEquals(
            mapOf(
                NotificationType.Mention to "@",
                NotificationType.Boost to "↻",
                NotificationType.Favourite to "★",
                NotificationType.Follow to "+",
                NotificationType.FollowRequest to "?",
                NotificationType.PollEnded to "▣",
                NotificationType.PostEdited to "✎",
                NotificationType.Reaction to "🔥",
                NotificationType.NewPost to "▶",
                NotificationType.Quote to "❝",
                NotificationType.ChatMention to "✉",
                NotificationType.Other to "·",
            ),
            glyphs,
        )
    }

    @Test
    fun `falls back to a plain glyph for a reaction without an emoji`() {
        val notification = NotificationFixtures.notification(NotificationType.Reaction, reaction = null)
        assertEquals("·", notification.glyph())
    }
}
