package zone.thewired.droid.feature.notifications

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationEmojiTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val wiredcat = CustomEmoji(shortcode = "wiredcat", url = "https://x.example/wiredcat.png")
    private val blobCat = CustomEmoji(shortcode = "blob-cat", url = "https://x.example/blob-cat.png")

    private fun show(notification: Notification) {
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                NotificationRow(
                    notification = notification,
                    now = NotificationFixtures.now,
                    onAction = { _, _ -> },
                    onOpenAccount = {},
                )
            }
        }
    }

    private fun emojiNodes(shortcode: String) =
        compose.onAllNodesWithContentDescription(":$shortcode:", useUnmergedTree = true)

    @Test
    fun `draws a custom reaction in the glyph and in the sentence`() {
        val actor = NotificationFixtures.actor(displayName = "xena")
        show(
            NotificationFixtures.notification(
                NotificationType.Reaction,
                actor = actor,
                reaction = NotificationFixtures.customReaction(),
            ),
        )

        compose.onNodeWithText("xena reacted :wiredcat:").assertIsDisplayed()
        emojiNodes("wiredcat").assertCountEquals(2)
    }

    @Test
    fun `keeps a Unicode reaction as plain text`() {
        show(NotificationFixtures.notification(NotificationType.Reaction, reaction = NotificationFixtures.reaction()))

        compose.onNodeWithText("Iwakura reacted 🔥").assertIsDisplayed()
        emojiNodes("🔥").assertCountEquals(0)
    }

    @Test
    fun `draws the custom emoji in the name of the actor`() {
        val actor = NotificationFixtures.actor(displayName = "Erin R4 :blob-cat:").copy(emojis = listOf(blobCat))
        show(NotificationFixtures.notification(NotificationType.Favourite, actor = actor))

        emojiNodes("blob-cat").assertCountEquals(1)
    }

    @Test
    fun `offers the emoji of the actor and the custom reaction to the sentence`() {
        val actor = NotificationFixtures.actor().copy(emojis = listOf(blobCat))
        val notification =
            NotificationFixtures.notification(
                NotificationType.Reaction,
                actor = actor,
                reaction = NotificationFixtures.customReaction(),
            )

        assertEquals(listOf(blobCat, wiredcat), notification.sentenceEmojis())
    }

    @Test
    fun `leaves a Unicode reaction out of the emoji of the sentence`() {
        val actor = NotificationFixtures.actor().copy(emojis = listOf(blobCat))
        val notification =
            NotificationFixtures.notification(
                NotificationType.Reaction,
                actor = actor,
                reaction = NotificationFixtures.reaction(),
            )

        assertEquals(listOf(blobCat), notification.sentenceEmojis())
    }

    @Test
    fun `has no emoji for a notification without a reaction or actor emoji`() {
        assertEquals(emptyList(), NotificationFixtures.notification(NotificationType.Boost).sentenceEmojis())
    }
}
