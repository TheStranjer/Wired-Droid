package zone.thewired.droid.core.testing

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.AccountPostsFilter
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.FilterDraft
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.NotificationGroup
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.PostEdit
import zone.thewired.droid.core.protocol.session.PostingDefaults
import zone.thewired.droid.core.protocol.session.ProfileEdit
import zone.thewired.droid.core.protocol.session.PushNotice
import zone.thewired.droid.core.protocol.session.PushSubscription
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import zone.thewired.droid.core.protocol.session.SearchType
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class FakeAccountSessionTest {
    private val unsupported = Outcome.Failure(SessionError.Unsupported(capability = null))
    private val session = FakeAccountSession(SampleData.accountKey())

    @Test
    fun `holds the account and capabilities it was built with`() {
        val capabilities = Capabilities(setOf(Capability.Polls))
        val custom = FakeAccountSession(SampleData.accountKey(), capabilities)

        assertEquals(SampleData.accountKey(), custom.account)
        assertEquals(capabilities, custom.capabilities)
        assertEquals(Capabilities.NONE, session.capabilities)
    }

    @Test
    fun `the home marker is unsupported and recorded by default and a test can answer it`() =
        runTest {
            assertEquals(unsupported, session.timelines.homeMarker())
            assertEquals(unsupported, session.timelines.saveHomeMarker("7"))
            session.timelines.homeMarker = { Outcome.Success(Marker(lastReadId = "7", version = 1)) }
            session.timelines.saveHomeMarker = { Outcome.Success(null) }

            assertEquals(Outcome.Success(Marker(lastReadId = "7", version = 1)), session.timelines.homeMarker())
            assertEquals(Outcome.Success(null), session.timelines.saveHomeMarker("8"))
            assertEquals(
                listOf("homeMarker", "saveHomeMarker 7", "homeMarker", "saveHomeMarker 8"),
                session.timelines.calls,
            )
        }

    @Test
    fun `timeline and profile calls are unsupported and recorded by default`() =
        runTest {
            assertEquals(unsupported, session.timelines.timeline(TimelineKind.Home, null))
            assertEquals(unsupported, session.timelines.timeline(TimelineKind.Hashtag("cats"), Cursor("c1")))
            assertEquals(unsupported, session.timelines.thread("7"))
            assertEquals(unsupported, session.timelines.post("7"))
            assertEquals(unsupported, session.profiles.profile("7"))
            assertEquals(unsupported, session.profiles.posts("7", null))
            assertEquals(unsupported, session.profiles.posts("7", Cursor("c2")))
            assertEquals(unsupported, session.profiles.relationship("7"))
            assertEquals(unsupported, session.profiles.setFollowing("7", true))
            assertEquals(unsupported, session.profiles.editableProfile())
            assertEquals(unsupported, session.profiles.updateProfile(ProfileEdit("Ada", "bio", emptyList())))

            assertEquals(
                listOf("timeline Home null", "timeline Hashtag(name=cats) c1", "thread 7", "post 7"),
                session.timelines.calls,
            )
            assertEquals(
                listOf(
                    "profile 7",
                    "posts 7 null",
                    "posts 7 c2",
                    "relationship 7",
                    "setFollowing 7 true",
                    "editableProfile",
                    "updateProfile Ada",
                ),
                session.profiles.calls,
            )
        }

    @Test
    fun `filtered posts answer as posts and are recorded with the filter`() =
        runTest {
            val page = Outcome.Success(Page(listOf(SampleData.post()), null, null))
            session.profiles.posts = { _, _ -> page }

            assertEquals(page, session.profiles.posts("7", null, AccountPostsFilter.Media))
            assertEquals("posts 7 null Media", session.profiles.calls.last())

            assertEquals(page, session.profiles.posts("7", null, AccountPostsFilter.WithReplies))
            assertEquals("posts 7 null", session.profiles.calls.last())
        }

    @Test
    fun `a test can answer posts by their filter`() =
        runTest {
            val page = Outcome.Success(Page(listOf(SampleData.post()), null, null))
            session.profiles.filteredPosts = { _, _, filter ->
                if (filter == AccountPostsFilter.Pinned) page else unsupported
            }

            assertEquals(page, session.profiles.posts("7", null, AccountPostsFilter.Pinned))
            assertEquals(unsupported, session.profiles.posts("7", null))
        }

    @Test
    fun `muting and blocking are unsupported and recorded by default`() =
        runTest {
            assertEquals(unsupported, session.profiles.setMuting("7", true))
            assertEquals(unsupported, session.profiles.setBlocking("7", false))

            assertEquals(listOf("setMuting 7 true", "setBlocking 7 false"), session.profiles.calls)
        }

    @Test
    fun `posting defaults are unsupported and recorded by default`() =
        runTest {
            val defaults = PostingDefaults(Visibility.Public, isSensitive = false)

            assertEquals(unsupported, session.profiles.updatePostingDefaults(defaults))

            assertEquals(listOf("posting defaults Public false"), session.profiles.calls)
        }

    @Test
    fun `reporting is unsupported and recorded by default`() =
        runTest {
            val outcome =
                session.profiles.report(
                    accountId = "7",
                    postIds = listOf("p1", "p2"),
                    comment = "spam",
                    isForwarded = true,
                )

            assertEquals(unsupported, outcome)

            assertEquals(listOf("report 7 p1,p2 true"), session.profiles.calls)
        }

    @Test
    fun `follow lists are unsupported and recorded by default`() =
        runTest {
            assertEquals(unsupported, session.profiles.followers("7", null))
            assertEquals(unsupported, session.profiles.following("7", Cursor("c3")))

            assertEquals(listOf("followers 7 null", "following 7 c3"), session.profiles.calls)
        }

    @Test
    fun `notification, search and publishing calls are unsupported and recorded by default`() =
        runTest {
            val upload =
                MediaUpload(fileName = "a.png", mimeType = "image/png", description = "alt", bytes = byteArrayOf(1))

            assertEquals(unsupported, session.notifications.notifications(null))
            assertEquals(unsupported, session.search.search("cats"))
            assertEquals(unsupported, session.search.resolveAccount("https://x.example/@a"))
            assertEquals(unsupported, session.search.searchPage("cats", SearchType.Posts, 20))
            assertEquals(unsupported, session.publishing.publish(PostDraft("hi", Visibility.Public)))
            assertEquals(unsupported, session.publishing.delete("7"))
            assertEquals(unsupported, session.publishing.upload(upload))
            assertEquals(unsupported, session.publishing.vote("p1", listOf(0, 1)))
            assertEquals(
                unsupported,
                session.publishing.schedule(PostDraft("hi", Visibility.Public), Instant.fromEpochSeconds(0)),
            )
            assertEquals(unsupported, session.publishing.media("m1"))
            assertEquals(unsupported, session.publishing.describeMedia("m1", "alt"))

            assertEquals(listOf("notifications null"), session.notifications.calls)
            assertEquals(
                listOf("search cats", "resolveAccount https://x.example/@a", "searchPage cats posts 20"),
                session.search.calls,
            )
            assertEquals(
                listOf(
                    "publish PostDraft(text=hi, visibility=Public, spoilerText=, isSensitive=false, " +
                        "mediaIds=[], poll=null, replyToId=null, quoteId=null, addressed=[], isMarkdown=false, " +
                        "idempotencyKey=null, language=null)",
                    "delete 7",
                    "upload a.png",
                    "vote p1 [0, 1]",
                    "schedule hi at 1970-01-01T00:00:00Z",
                    "media m1",
                    "describeMedia m1 alt",
                ),
                session.publishing.calls,
            )
        }

    @Test
    fun `source and edit are unsupported and recorded by default`() =
        runTest {
            assertEquals(unsupported, session.publishing.source("1"))
            assertEquals(unsupported, session.publishing.edit("1", PostEdit(text = "x")))

            assertEquals(
                listOf(
                    "source 1",
                    "edit 1 PostEdit(text=x, spoilerText=, isSensitive=false, mediaIds=[], " +
                        "mediaDescriptions={}, isMarkdown=false)",
                ),
                session.publishing.calls,
            )
        }

    @Test
    fun `unread calls are unsupported and recorded by default and a test can answer them`() =
        runTest {
            assertEquals(unsupported, session.notifications.unreadCount())
            assertEquals(unsupported, session.notifications.markRead("9"))
            assertEquals(listOf("unreadCount", "markRead 9"), session.notifications.calls)

            session.notifications.unreadCount = { Outcome.Success(3) }
            session.notifications.markRead = { Outcome.Success(Unit) }

            assertEquals(Outcome.Success(3), session.notifications.unreadCount())
            assertEquals(Outcome.Success(Unit), session.notifications.markRead("9"))
        }

    @Test
    fun `grouped notifications are unsupported and recorded by default and a test can answer them`() =
        runTest {
            val kinds = setOf(NotificationType.Mention, NotificationType.Follow)
            assertEquals(unsupported, session.notifications.groupedNotifications(null))
            assertEquals(listOf("groupedNotifications null"), session.notifications.calls)
            assertEquals(unsupported, session.notifications.groupedNotifications(null, kinds))
            assertEquals("groupedNotifications null types=Follow,Mention", session.notifications.calls.last())

            val page = Page<NotificationGroup>(items = emptyList(), next = null, previous = null)
            session.notifications.groupedNotifications = { _, _ -> Outcome.Success(page) }

            assertEquals(Outcome.Success(page), session.notifications.groupedNotifications(null))
        }

    @Test
    fun `the plain list records the kinds it was asked for`() =
        runTest {
            assertEquals(unsupported, session.notifications.notifications(null, setOf(NotificationType.Mention)))

            assertEquals(listOf("notifications null types=Mention"), session.notifications.calls)
        }

    @Test
    fun `follow request calls are unsupported and recorded by default and a test can answer them`() =
        runTest {
            assertEquals(unsupported, session.notifications.followRequests(null))
            assertEquals(unsupported, session.notifications.authorizeFollowRequest("9"))
            assertEquals(unsupported, session.notifications.rejectFollowRequest("9"))
            assertEquals(
                listOf("followRequests null", "authorizeFollowRequest 9", "rejectFollowRequest 9"),
                session.notifications.calls,
            )

            val page = Page<Author>(items = emptyList(), next = null, previous = null)
            session.notifications.followRequests = { Outcome.Success(page) }
            session.notifications.authorizeFollowRequest = { Outcome.Success(Unit) }
            session.notifications.rejectFollowRequest = { Outcome.Success(Unit) }

            assertEquals(Outcome.Success(page), session.notifications.followRequests(null))
            assertEquals(Outcome.Success(Unit), session.notifications.authorizeFollowRequest("9"))
            assertEquals(Outcome.Success(Unit), session.notifications.rejectFollowRequest("9"))
        }

    @Test
    fun `the read marker is unsupported and recorded by default and a test can answer it`() =
        runTest {
            assertEquals(unsupported, session.notifications.readMarker())
            assertEquals(listOf("readMarker"), session.notifications.calls)

            session.notifications.readMarker = { Outcome.Success("7") }

            assertEquals(Outcome.Success("7"), session.notifications.readMarker())
        }

    @Test
    fun `emoji calls are unsupported and recorded by default and a test can answer them`() =
        runTest {
            assertEquals(unsupported, session.emojis.customEmojis())
            assertEquals(listOf("customEmojis"), session.emojis.calls)

            val emoji = CustomEmoji(shortcode = "blob", url = "https://x.example/blob.png")
            session.emojis.customEmojis = { Outcome.Success(listOf(emoji)) }

            assertEquals(Outcome.Success(listOf(emoji)), session.emojis.customEmojis())
        }

    @Test
    fun `pinning is unsupported and recorded by default`() =
        runTest {
            assertEquals(unsupported, session.interactions.setPinned("1", true))
            assertEquals(listOf("setPinned 1 true"), session.interactions.calls)
        }

    @Test
    fun `interaction and direct message calls are unsupported and recorded by default`() =
        runTest {
            assertEquals(unsupported, session.interactions.setFavourite("7", true))
            assertEquals(unsupported, session.interactions.setBoost("7", false))
            assertEquals(unsupported, session.interactions.setBookmark("7", true))
            assertEquals(unsupported, session.interactions.setReaction("7", "x", true))
            assertEquals(unsupported, session.directMessages.conversations(null))
            assertEquals(unsupported, session.directMessages.chats(Cursor("c3")))
            assertEquals(unsupported, session.directMessages.chatMessages("5", null))
            assertEquals(unsupported, session.directMessages.sendChatMessage("5", "hello"))
            assertEquals(unsupported, session.directMessages.openChat("9"))

            assertEquals(
                listOf("setFavourite 7 true", "setBoost 7 false", "setBookmark 7 true", "setReaction 7 x true"),
                session.interactions.calls,
            )
            assertEquals(
                listOf(
                    "conversations null",
                    "chats c3",
                    "chatMessages 5 null",
                    "sendChatMessage 5 hello",
                    "openChat 9",
                ),
                session.directMessages.calls,
            )
        }

    @Test
    fun `engagement calls are unsupported and recorded by default`() =
        runTest {
            assertEquals(unsupported, session.interactions.favouritedBy("7", null))
            assertEquals(unsupported, session.interactions.boostedBy("7", Cursor("c4")))
            assertEquals(unsupported, session.interactions.quotedBy("7", null))
            assertEquals(unsupported, session.interactions.reactionAccounts("7"))

            assertEquals(
                listOf("favouritedBy 7 null", "boostedBy 7 c4", "quotedBy 7 null", "reactionAccounts 7"),
                session.interactions.calls,
            )
        }

    @Test
    fun `push and settings calls are unsupported and recorded by default`() =
        runTest {
            val subscription = PushSubscription("https://push.example/1", "key", "secret")

            assertEquals(unsupported, session.push.subscribe(subscription))
            assertEquals(unsupported, session.push.unsubscribe())
            assertNull(session.push.decode("{}"))
            assertEquals(unsupported, session.settingsStore.read("droid"))
            assertEquals(unsupported, session.settingsStore.write("droid", "{}"))

            assertEquals(
                listOf("subscribe https://push.example/1", "unsubscribe", "decode {}"),
                session.push.calls,
            )
            assertEquals(listOf("read droid", "write droid {}"), session.settingsStore.calls)
        }

    @Test
    fun `list calls are unsupported and recorded by default`() =
        runTest {
            assertEquals(unsupported, session.lists.lists())
            assertEquals(unsupported, session.lists.create("friends"))
            assertEquals(unsupported, session.lists.rename("7", "pals"))
            assertEquals(unsupported, session.lists.delete("7"))
            assertEquals(unsupported, session.lists.members("7", null))
            assertEquals(unsupported, session.lists.addMember("7", "42"))
            assertEquals(unsupported, session.lists.removeMember("7", "42"))
            assertEquals(unsupported, session.lists.followedAccounts("ada"))

            assertEquals(
                listOf(
                    "lists",
                    "create friends",
                    "rename 7 pals",
                    "delete 7",
                    "members 7 null",
                    "add 7 42",
                    "remove 7 42",
                    "followed ada",
                ),
                session.lists.calls,
            )
        }

    @Test
    fun `scrobble calls are unsupported and recorded by default`() =
        runTest {
            assertEquals(unsupported, session.scrobbles.scrobble(ScrobbleDraft("Duvet")))
            assertEquals(unsupported, session.scrobbles.scrobbles("1", null))

            assertEquals(listOf("scrobble Duvet", "scrobbles 1 null"), session.scrobbles.calls)
        }

    @Test
    fun `records the limit of a listens call`() =
        runTest {
            assertEquals(unsupported, session.scrobbles.scrobbles("1", null, limit = 1))

            assertEquals(listOf("scrobbles 1 null limit 1"), session.scrobbles.calls)
        }

    @Test
    fun `filter calls are unsupported and recorded by default`() =
        runTest {
            val draft =
                FilterDraft(
                    title = "t",
                    contexts = setOf(FilterContext.Home),
                    action = FilterAction.Warn,
                    keywords = emptyList(),
                )

            assertEquals(unsupported, session.filters.filters())
            assertEquals(unsupported, session.filters.create(draft))
            assertEquals(unsupported, session.filters.update("1", draft))
            assertEquals(unsupported, session.filters.delete("1"))

            assertEquals(listOf("filters", "create t", "update 1 t", "delete 1"), session.filters.calls)
        }

    @Test
    fun `a sample listen is by the sample author and dated like the sample post`() {
        val listen = SampleData.scrobble()
        val other = SampleData.scrobble("s2", "Twilight")

        assertEquals("s1", listen.id)
        assertEquals("Duvet", listen.title)
        assertEquals(SampleData.author(), listen.account)
        assertEquals(SampleData.post().createdAt, listen.createdAt)
        assertEquals("s2", other.id)
        assertEquals("Twilight", other.title)
    }

    @Test
    fun `push decoding can be set by a test`() {
        val notice = PushNotice(notificationId = "5", type = "mention", title = "t", body = "b")
        session.push.decode = { notice }

        assertEquals(notice, session.push.decode("anything"))
    }

    @Test
    fun `events are empty by default and the call is recorded`() =
        runTest {
            assertTrue(
                session.streaming
                    .events()
                    .toList()
                    .isEmpty(),
            )
            assertEquals(listOf("events"), session.streaming.calls)
        }

    @Test
    fun `replacing a lambda changes the answer`() =
        runTest {
            val post = SampleData.post()
            session.timelines.timeline = { _, _ -> Outcome.Success(Page(listOf(post), null, null)) }
            session.streaming.events = { flowOf(StreamEvent.PostDeleted("7")) }

            val outcome = session.timelines.timeline(TimelineKind.Local, null)

            assertEquals(Outcome.Success(Page(listOf(post), null, null)), outcome)
            assertEquals(unsupported, session.timelines.thread("7"))
            assertEquals(listOf<StreamEvent>(StreamEvent.PostDeleted("7")), session.streaming.events().toList())
        }

    @Test
    fun `sample data builders agree with each other`() {
        val author = SampleData.author("42")
        val post = SampleData.post("9", author)

        assertEquals("42", author.id)
        assertEquals("user42", author.handle.user)
        assertEquals(author, post.author)
        assertEquals("9", post.id)
        assertEquals("9", post.timelineKey)
        assertEquals(SampleData.post(), SampleData.post())
        assertEquals(SampleData.author("1"), SampleData.post().author)
        assertEquals(SampleData.accountKey().server.host, author.handle.host)
        assertEquals(SampleData.accountKey(), SampleData.accountKey())
    }
}
