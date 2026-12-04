package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.PostAction
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationsScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val performed = mutableListOf<Pair<String, PostAction>>()
    private val opened = mutableListOf<Author>()
    private var shows = 0
    private val selected = mutableListOf<NotificationFilter>()

    private fun states(
        refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
        append: LoadState = LoadState.NotLoading(endOfPaginationReached = true),
    ): LoadStates =
        LoadStates(
            refresh = refresh,
            prepend = LoadState.NotLoading(endOfPaginationReached = true),
            append = append,
        )

    private fun show(
        notifications: List<Notification>,
        loadStates: LoadStates = states(),
        newCount: Int = 0,
    ) {
        showEntries(entries = notifications.map { it.asEntry() }, loadStates = loadStates, newCount = newCount)
    }

    private fun showEntries(
        entries: List<NotificationEntry>,
        filters: List<NotificationFilter> = listOf(NotificationFilter.All),
        filter: NotificationFilter = NotificationFilter.All,
        loadStates: LoadStates = states(),
        newCount: Int = 0,
    ) {
        compose.setContent {
            val items = flowOf(PagingData.from(entries, loadStates)).collectAsLazyPagingItems()
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    NotificationsScreen(
                        items = items,
                        now = NotificationFixtures.now,
                        onAction = { post, action -> performed += post.id to action },
                        onOpenAccount = { opened += it },
                        newCount = newCount,
                        onShowNew = { shows++ },
                        filters = FilterChoices(filters),
                        filter = filter,
                        onSelectFilter = { selected += it },
                    )
                }
            }
        }
    }

    /** Shows one notification of [type] and expects every one of [texts] on the screen. */
    private fun assertShowsRow(
        type: NotificationType,
        vararg texts: String,
        notification: Notification = NotificationFixtures.notification(type),
    ) {
        show(listOf(notification))
        texts.forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `starts with its header`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Mention)))
        compose.onNodeWithText("> notifications").assertIsDisplayed()
    }

    @Test
    fun `shows a mention with the whole post`() {
        assertShowsRow(NotificationType.Mention, "Iwakura mentioned you", "Hello notification 1")
        compose.onNodeWithContentDescription("reply 1").assertIsDisplayed()
    }

    @Test
    fun `shows a boost with an excerpt of the post`() =
        assertShowsRow(NotificationType.Boost, "Iwakura boosted", "Hello notification 1")

    @Test
    fun `shows a favourite with an excerpt of the post`() =
        assertShowsRow(NotificationType.Favourite, "Iwakura favourited", "Hello notification 1")

    @Test
    fun `shows a reaction with its emoji`() {
        val reaction = NotificationFixtures.reaction()
        assertShowsRow(
            NotificationType.Reaction,
            "Iwakura reacted 🔥",
            "Hello notification 1",
            notification = NotificationFixtures.notification(NotificationType.Reaction, reaction = reaction),
        )
    }

    @Test
    fun `shows a custom emoji reaction with its image`() =
        assertShowsRow(
            NotificationType.Reaction,
            "Iwakura reacted :wiredcat:",
            "Hello notification 1",
            notification =
                NotificationFixtures.notification(
                    NotificationType.Reaction,
                    reaction = NotificationFixtures.customReaction(),
                ),
        )

    @Test
    fun `shows that a poll ended with an excerpt of the post`() =
        assertShowsRow(NotificationType.PollEnded, "a poll ended", "Hello notification 1")

    @Test
    fun `shows an edit with an excerpt of the post`() =
        assertShowsRow(NotificationType.PostEdited, "Iwakura edited a post", "Hello notification 1")

    @Test
    fun `shows a new post with an excerpt of the post`() =
        assertShowsRow(NotificationType.NewPost, "Iwakura posted", "Hello notification 1")

    @Test
    fun `shows a quote with an excerpt of the quoting post`() {
        val quote =
            NotificationFixtures.notification(
                NotificationType.Quote,
                actor = NotificationFixtures.actor(displayName = "alice"),
                post = NotificationFixtures.post(content = "<p>Quoting you</p>"),
            )
        assertShowsRow(NotificationType.Quote, "alice quoted your post", "Quoting you", notification = quote)
    }

    @Test
    fun `opens the thread of the quoting post when a quote is tapped`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Quote)))
        compose.onNodeWithText("Hello notification 1").performClick()
        assertEquals<List<Pair<String, PostAction>>>(listOf("1" to PostAction.OpenThread), performed)
    }

    @Test
    fun `shows a chat message as a summary`() =
        assertShowsRow(
            NotificationType.ChatMention,
            "xena sent you a chat message",
            notification =
                NotificationFixtures.notification(
                    NotificationType.ChatMention,
                    actor = NotificationFixtures.actor(displayName = "xena"),
                    post = null,
                ),
        )

    @Test
    fun `shows the actor's avatar on a favourite`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Favourite)))
        compose.onAllNodesWithTag(ACTOR_AVATAR_TAG, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun `shows exactly one avatar on a follow`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Follow, post = null)))
        compose.onAllNodesWithTag(ACTOR_AVATAR_TAG, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun `shows no avatar on a poll or a type it does not know`() {
        val poll = NotificationFixtures.notification(NotificationType.PollEnded, id = "poll")
        val other = NotificationFixtures.notification(NotificationType.Other, id = "other", post = null)
        show(listOf(poll, other))
        compose.onAllNodesWithTag(ACTOR_AVATAR_TAG, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `shows the share of each option of an ended poll`() {
        val post = NotificationFixtures.post().copy(poll = NotificationFixtures.poll(listOf(6, 4)))
        show(listOf(NotificationFixtures.notification(NotificationType.PollEnded, post = post)))
        compose.onNodeWithText("yes — 60%").assertIsDisplayed()
        compose.onNodeWithText("no — 40%").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows 0 percent for every option of a poll without votes`() {
        val post = NotificationFixtures.post().copy(poll = NotificationFixtures.poll(listOf(0, 0)))
        show(listOf(NotificationFixtures.notification(NotificationType.PollEnded, post = post)))
        compose.onNodeWithText("yes — 0%").assertIsDisplayed()
        compose.onNodeWithText("no — 0%").assertIsDisplayed()
    }

    @Test
    fun `shows a follow with the handle of the account`() =
        assertShowsRow(
            NotificationType.Follow,
            "Iwakura followed you",
            "@user7@example.com",
            notification = NotificationFixtures.notification(NotificationType.Follow, post = null),
        )

    @Test
    fun `shows a follow request with the handle of the account`() =
        assertShowsRow(
            NotificationType.FollowRequest,
            "Iwakura wants to follow you",
            "@user7@example.com",
            notification = NotificationFixtures.notification(NotificationType.FollowRequest, post = null),
        )

    @Test
    fun `shows a type it does not know as a summary`() =
        assertShowsRow(
            NotificationType.Other,
            "something happened",
            notification = NotificationFixtures.notification(NotificationType.Other, post = null),
        )

    @Test
    fun `shows how long ago it happened`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Boost)))
        compose.onNodeWithText("1d").assertIsDisplayed()
    }

    @Test
    fun `names the actor by handle when the display name is blank`() {
        val actor = NotificationFixtures.actor(displayName = "")
        show(listOf(NotificationFixtures.notification(NotificationType.Boost, actor = actor)))
        compose.onNodeWithText("@user7@example.com boosted").assertIsDisplayed()
    }

    @Test
    fun `shows only the summary when a post is missing`() {
        val boost = NotificationFixtures.notification(NotificationType.Boost, post = null)
        val mention = NotificationFixtures.notification(NotificationType.Mention, id = "m", post = null)
        show(listOf(boost, mention))
        compose.onNodeWithText("Iwakura boosted").assertIsDisplayed()
        compose.onNodeWithText("Iwakura mentioned you").assertIsDisplayed()
    }

    @Test
    fun `shows a reaction without its emoji when the server sent none`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Reaction, reaction = null)))
        compose.onNode(hasText("Iwakura reacted", substring = true)).assertIsDisplayed()
    }

    @Test
    fun `opens the thread when the excerpt is tapped`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Favourite)))
        compose.onNodeWithText("Hello notification 1").performClick()
        assertEquals<List<Pair<String, PostAction>>>(listOf("1" to PostAction.OpenThread), performed)
    }

    @Test
    fun `opens the thread when a mention is tapped`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Mention)))
        compose.onNodeWithText("Hello notification 1").performClick()
        assertEquals<List<Pair<String, PostAction>>>(listOf("1" to PostAction.OpenThread), performed)
    }

    @Test
    fun `opens the profile when a follow is tapped`() {
        val follow = NotificationFixtures.notification(NotificationType.Follow, post = null)
        show(listOf(follow))
        compose.onNodeWithText("Iwakura followed you").performClick()
        assertEquals(listOf(follow.account), opened)
    }

    @Test
    fun `opens the profile when a follow request is tapped`() {
        val request = NotificationFixtures.notification(NotificationType.FollowRequest, post = null)
        show(listOf(request))
        // The handle itself, not the middle of the row, where the answer buttons may be.
        compose.onNodeWithText("@user7@example.com", useUnmergedTree = true).performClick()
        assertEquals(listOf(request.account), opened)
    }

    @Test
    fun `shows a message for a list with nothing in it`() {
        show(emptyList())
        compose.onNodeWithText("nothing here yet").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows the error and a retry button when the first load failed`() {
        val error = LoadState.Error(SessionErrorException(SessionError.NotFound))
        show(emptyList(), states(refresh = error))
        compose.onNodeWithText("couldn’t load: not found").assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows a failed refresh above the notifications`() {
        val error = LoadState.Error(SessionErrorException(SessionError.NotFound))
        show(listOf(NotificationFixtures.notification(NotificationType.Mention)), states(refresh = error))
        compose.onNodeWithText("couldn’t refresh: not found").assertIsDisplayed()
        compose.onNodeWithText("Hello notification 1").assertIsDisplayed()
    }

    @Test
    fun `shows no empty message while the list refreshes`() {
        show(emptyList(), states(refresh = LoadState.Loading))
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }

    @Test
    fun `shows the loading row during the first load`() {
        show(emptyList(), states(refresh = LoadState.Loading))
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertIsDisplayed()
    }

    @Test
    fun `shows a progress bar while the next page loads`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Boost)), states(append = LoadState.Loading))
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertIsDisplayed()
    }

    @Test
    fun `shows a retry button when the next page failed`() {
        val error = LoadState.Error(SessionErrorException(SessionError.Unauthorized))
        show(listOf(NotificationFixtures.notification(NotificationType.Boost)), states(append = error))
        compose.onNodeWithText("Iwakura boosted").assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").performClick()
    }

    @Test
    fun `loads again when retry is pressed after a failed first load`() {
        var isFailing = true
        val boost = NotificationFixtures.notification(NotificationType.Boost)
        val pager =
            sessionPager<NotificationEntry> {
                if (isFailing) {
                    Outcome.Failure(SessionError.NotFound)
                } else {
                    Outcome.Success(Page(items = listOf(boost.asEntry()), next = null, previous = null))
                }
            }
        compose.setContent {
            val items = pager.flow.collectAsLazyPagingItems()
            WiredTheme {
                NotificationsScreen(
                    items = items,
                    now = NotificationFixtures.now,
                    onAction = { _, _ -> },
                    onOpenAccount = {},
                )
            }
        }
        compose.waitUntilExactlyOneExists(hasText("couldn’t load: not found"), timeoutMillis = WAIT_MILLIS)
        isFailing = false
        compose.onNodeWithContentDescription("retry").performClick()
        compose.waitUntilExactlyOneExists(hasText("Iwakura boosted"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `offers the new notifications at the top and shows them when tapped`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Mention)), newCount = 2)
        compose.onNodeWithContentDescription("2 new").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("2 new").performClick()
        assertEquals(1, shows)
    }

    @Test
    fun `offers nothing when no notification is new`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Mention)))
        compose.onNodeWithText("[0 new]").assertDoesNotExist()
    }

    /** A row of [count] notifications of [type] caused first by Alice. */
    private fun group(
        type: NotificationType,
        count: Int,
        reaction: Reaction? = null,
    ): NotificationEntry {
        val alice = NotificationFixtures.actor(displayName = "Alice")
        return NotificationFixtures
            .notification(type, actor = alice, reaction = reaction)
            .asEntry()
            .copy(count = count)
    }

    @Test
    fun `shows the filters above the list when there is a choice`() {
        showEntries(
            entries = listOf(NotificationFixtures.notification(NotificationType.Mention).asEntry()),
            filters = NotificationFilter.entries,
            filter = NotificationFilter.Follows,
        )
        compose.onNodeWithContentDescription("all").assertIsDisplayed()
        compose.onNodeWithContentDescription("follows").assertIsSelected()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows no filters when there is no choice`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Mention)))
        compose.onNodeWithContentDescription("all").assertDoesNotExist()
    }

    @Test
    fun `tapping a filter tells the screen's caller`() {
        showEntries(entries = emptyList(), filters = NotificationFilter.entries)
        compose.onNodeWithContentDescription("mentions").performClick()
        assertEquals(listOf(NotificationFilter.Mentions), selected)
    }

    @Test
    fun `a follow group names how many others followed`() {
        showEntries(listOf(group(NotificationType.Follow, count = 3)))
        compose.onNodeWithText("Alice and 2 others followed you").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `a group of two names one other`() {
        showEntries(listOf(group(NotificationType.Boost, count = 2)))
        compose.onNodeWithText("Alice and 1 other boosted").assertIsDisplayed()
    }

    @Test
    fun `a favourite group and a reaction group name the others`() {
        val reaction = NotificationFixtures.reaction()
        showEntries(
            listOf(
                group(NotificationType.Favourite, count = 5),
                group(NotificationType.Reaction, count = 2, reaction = reaction),
            ),
        )
        compose.onNodeWithText("Alice and 4 others favourited").assertIsDisplayed()
        compose.onNodeWithText("Alice and 1 other reacted 🔥").assertIsDisplayed()
    }

    @Test
    fun `a group of a kind without a group sentence reads as one`() {
        showEntries(listOf(group(NotificationType.Mention, count = 2)))
        compose.onNodeWithText("Alice mentioned you").assertIsDisplayed()
    }
}

/** How long a test lets the pager load on its own thread before it gives up. */
private const val WAIT_MILLIS = 10_000L
