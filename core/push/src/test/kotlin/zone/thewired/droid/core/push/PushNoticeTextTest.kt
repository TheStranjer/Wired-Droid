package zone.thewired.droid.core.push

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.protocol.session.PushNotice
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The display name of the sample account. */
private const val NAME = "User 1 :blobcat:"

/** The handle of the sample account. */
private const val HANDLE = "@user1@example.com"

/** Checks the wording of system notifications. */
@RunWith(AndroidJUnit4::class)
class PushNoticeTextTest {
    private val text = PushNoticeText(ApplicationProvider.getApplicationContext<Application>())
    private val post = SampleData.post().copy(spoilerText = "")

    private fun notification(
        type: NotificationType,
        about: Post? = post,
        reaction: Reaction? = null,
    ): Notification =
        Notification(
            id = "n1",
            type = type,
            createdAt = Instant.fromEpochSeconds(0),
            account = SampleData.author(),
            post = about,
            reaction = reaction,
        )

    @Test
    fun `says who mentioned you and shows the post's excerpt`() {
        val expected =
            PushNotice(
                notificationId = "n1",
                type = "Mention",
                title = "$NAME mentioned you",
                body = "Post 1 #sample :blobcat:",
            )

        assertEquals(expected, text.notice(notification(NotificationType.Mention)))
    }

    @Test
    fun `titles every type that has a plain sentence`() {
        val titles =
            mapOf(
                NotificationType.Boost to "$NAME boosted your post",
                NotificationType.Favourite to "$NAME favourited your post",
                NotificationType.PollEnded to "A poll has ended",
                NotificationType.PostEdited to "$NAME edited a post",
                NotificationType.NewPost to "$NAME posted",
                NotificationType.Follow to "$NAME followed you",
                NotificationType.FollowRequest to "$NAME wants to follow you",
                NotificationType.Quote to "$NAME quoted your post",
                NotificationType.ChatMention to "$NAME sent you a chat message",
                NotificationType.Other to "New notification from $NAME",
            )

        titles.forEach { (type, title) ->
            val notice = text.notice(notification(type))
            assertEquals(title, notice.title)
            assertEquals(type.name, notice.type)
            assertEquals("n1", notice.notificationId)
        }
    }

    @Test
    fun `shows a Unicode reaction as it is`() {
        val reaction = Reaction(emoji = "🔥", url = null, count = 1, isMine = false)

        val notice = text.notice(notification(NotificationType.Reaction, reaction = reaction))

        assertEquals("$NAME reacted 🔥 to your post", notice.title)
    }

    @Test
    fun `shows a custom reaction as its shortcode`() {
        val reaction = Reaction(emoji = "blobcat", url = "https://example.com/b.png", count = 1, isMine = false)

        val notice = text.notice(notification(NotificationType.Reaction, reaction = reaction))

        assertEquals("$NAME reacted :blobcat: to your post", notice.title)
    }

    @Test
    fun `leaves the emoji out when the reaction is unknown`() {
        val notice = text.notice(notification(NotificationType.Reaction))

        assertEquals("$NAME reacted  to your post", notice.title)
    }

    @Test
    fun `shows the handle under a follow and a follow request`() {
        assertEquals(HANDLE, text.notice(notification(NotificationType.Follow, about = null)).body)
        assertEquals(HANDLE, text.notice(notification(NotificationType.FollowRequest, about = null)).body)
    }

    @Test
    fun `names nobody and shows no text for a poll without a post`() {
        val notice = text.notice(notification(NotificationType.PollEnded, about = null))

        assertEquals("A poll has ended", notice.title)
        assertEquals("", notice.body)
    }

    @Test
    fun `calls an account without a display name by its handle`() {
        val nameless = SampleData.author().copy(displayName = " ")

        val notice = text.notice(notification(NotificationType.Boost).copy(account = nameless))

        assertEquals("$HANDLE boosted your post", notice.title)
    }

    @Test
    fun `shows the content warning instead of the text it hides`() {
        val notice = text.notice(notification(NotificationType.Mention, about = SampleData.post()))

        assertEquals("Sample warning", notice.body)
    }
}
