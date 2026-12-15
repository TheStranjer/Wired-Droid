package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.PostFilter
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.protocol.session.TimelineList
import zone.thewired.droid.core.ui.post.PostAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Enough posts that the list is longer than the screen and has to scroll. */
private const val MANY_POSTS = 30

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimelineScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val selected = mutableListOf<TimelineKind>()
    private val performed = mutableListOf<Pair<String, PostAction>>()
    private var composes = 0
    private var shows = 0
    private var scrobbles = 0
    private val twoLists = listOf(TimelineList("7", "friends"), TimelineList("8", "music"))

    /** A load the server could not be reached for. */
    private val offline = LoadState.Error(SessionErrorException(SessionError.Network(detail = "offline")))

    private val actions =
        TimelineActions(
            onSelectKind = { selected += it },
            onRefresh = {},
            onAction = { post, action -> performed += post.id to action },
            onCompose = { composes++ },
            onShowNew = { shows++ },
            onScrobble = { scrobbles++ },
        )

    private fun show(
        kind: TimelineKind = TimelineKind.Home,
        posts: List<Post> = listOf(TimelineFixtures.post("1"), TimelineFixtures.post("2")),
        refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
        message: String? = null,
        newCount: Int = 0,
        isScrobbleAvailable: Boolean = false,
        lists: List<TimelineList> = emptyList(),
        mediatorRefresh: LoadState? = null,
        onOpenLists: (() -> Unit)? = null,
        discovery: TimelineKind? = null,
        interests: InterestPickerState? = null,
        connectedPreferences: ConnectedPreferences? = null,
        seenBefore: Set<String> = emptySet(),
    ) {
        val states = loadStates(refresh)
        val data = PagingData.from(posts, states, mediatorLoadStates = mediatorRefresh?.let { loadStates(it) })
        compose.setContent {
            val items = flowOf(data).collectAsLazyPagingItems()
            val snackbar = remember { SnackbarHostState() }
            message?.let { LaunchedEffect(it) { snackbar.showSnackbar(it) } }
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    TimelineScreen(
                        state =
                            TimelineUiState(
                                kind = kind,
                                newCount = newCount,
                                isScrobbleAvailable = isScrobbleAvailable,
                                lists = lists,
                                discovery = discovery,
                                interests = interests,
                                connectedPreferences = connectedPreferences,
                                seenBefore = seenBefore,
                            ),
                        posts = items,
                        now = TimelineFixtures.now,
                        actions = actions.copy(onOpenLists = onOpenLists),
                        snackbar = snackbar,
                    )
                }
            }
        }
    }

    /** Load states whose refresh is [refresh], with nothing more to load at either end. */
    private fun loadStates(refresh: LoadState): LoadStates =
        LoadStates(
            refresh = refresh,
            prepend = LoadState.NotLoading(endOfPaginationReached = true),
            append = LoadState.NotLoading(endOfPaginationReached = true),
        )

    @Test
    fun `says the posts are the saved ones when the server cannot be reached`() {
        show(mediatorRefresh = offline)
        compose.onNodeWithText("cannot reach the server: showing saved posts").assertIsDisplayed()
        compose.onNodeWithText("Hello timeline 1").assertIsDisplayed()
        compose.onNodeWithText("Hello timeline 2").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("retry").performClick()
    }

    @Test
    fun `says nothing about saved posts when the server answered`() {
        show(mediatorRefresh = LoadState.NotLoading(endOfPaginationReached = false))
        compose.onNodeWithText("cannot reach the server: showing saved posts").assertDoesNotExist()
    }

    @Test
    fun `an empty list keeps the footer's error`() {
        show(posts = emptyList(), mediatorRefresh = offline)
        compose.onNodeWithText("cannot reach the server: showing saved posts").assertDoesNotExist()
        compose.onNodeWithContentDescription("retry").assertIsDisplayed()
    }

    @Test
    fun `shows the posts under the kind switcher`() {
        show()
        compose.onNodeWithText("Hello timeline 1").assertIsDisplayed()
        compose.onNodeWithText("Hello timeline 2").assertIsDisplayed()
        compose.onNodeWithContentDescription("home").assertIsSelected()
        compose.onNodeWithContentDescription("local").assertIsNotSelected()
        compose.onNodeWithContentDescription("fediverse").assertIsNotSelected()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `names home as the root of the path`() {
        show()
        compose.onNodeWithText("> home").assertIsDisplayed()
    }

    @Test
    fun `names local under home`() {
        show(kind = TimelineKind.Local)
        compose.onNodeWithText("> home/local").assertIsDisplayed()
    }

    @Test
    fun `names the fediverse under home`() {
        show(kind = TimelineKind.Federated)
        compose.onNodeWithText("> home/fediverse").assertIsDisplayed()
    }

    @Test
    fun `names a list under home`() {
        show(kind = TimelineKind.List("7", "friends"), lists = twoLists)
        compose.onNodeWithText("> home/friends").assertIsDisplayed()
    }

    @Test
    fun `names connected under home`() {
        show(kind = TimelineKind.Connected)
        compose.onNodeWithText("> home/connected").assertIsDisplayed()
    }

    @Test
    fun `names trending under home`() {
        show(kind = TimelineKind.Trending)
        compose.onNodeWithText("> home/trending").assertIsDisplayed()
    }

    @Test
    fun `offers connected right after home`() {
        show(discovery = TimelineKind.Connected)
        compose.onNodeWithContentDescription("connected").assertIsDisplayed()
        val home = compose.onNodeWithContentDescription("home").getBoundsInRoot()
        val connected = compose.onNodeWithContentDescription("connected").getBoundsInRoot()
        val local = compose.onNodeWithContentDescription("local").getBoundsInRoot()
        assertTrue(home.left < connected.left && connected.left < local.left)
        compose.onNodeWithContentDescription("connected").performClick()
        assertEquals(listOf<TimelineKind>(TimelineKind.Connected), selected)
    }

    @Test
    fun `offers trending where there is no connected`() {
        show(discovery = TimelineKind.Trending)
        compose.onNodeWithContentDescription("trending").assertIsDisplayed()
    }

    @Test
    fun `offers no discovery timeline when the server has none`() {
        show()
        compose.onNodeWithContentDescription("connected").assertDoesNotExist()
        compose.onNodeWithContentDescription("trending").assertDoesNotExist()
    }

    @Test
    fun `an empty connected timeline says everyone is connected`() {
        show(
            kind = TimelineKind.Connected,
            posts = emptyList(),
            refresh = LoadState.NotLoading(endOfPaginationReached = true),
            discovery = TimelineKind.Connected,
        )
        compose.onNodeWithText("everyone is connected.").assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }

    @Test
    fun `the switcher on connected`() {
        show(kind = TimelineKind.Connected, discovery = TimelineKind.Connected)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows the interest picker on connected`() {
        show(kind = TimelineKind.Connected, interests = InterestPickerState(tags = listOf("lain")))
        compose.onNodeWithText("> pick a few interests").assertIsDisplayed()
    }

    @Test
    fun `shows no interest picker elsewhere`() {
        show(kind = TimelineKind.Home, interests = InterestPickerState(tags = listOf("lain")))
        compose.onNodeWithText("> pick a few interests").assertDoesNotExist()
    }

    @Test
    fun `the consent dialog shows when the reader is asked`() {
        show(kind = TimelineKind.Connected, connectedPreferences = ConnectedPreferences(consent = null))
        compose.onNodeWithText("> how connected works for you").assertIsDisplayed()
    }

    @Test
    fun `no consent dialog once the reader chose`() {
        val chose = ConnectedPreferences(consent = ConnectedConsent.Connected)
        show(kind = TimelineKind.Connected, connectedPreferences = chose)
        compose.onNodeWithText("> how connected works for you").assertDoesNotExist()
    }

    @Test
    fun `labels a post on Connected that was not seen before`() {
        show(kind = TimelineKind.Connected, seenBefore = setOf("1"))
        compose.onNodeWithContentDescription("New since you last looked").assertIsDisplayed()
    }

    @Test
    fun `labels no post on Home`() {
        show(kind = TimelineKind.Home, seenBefore = setOf("1"))
        compose.onNodeWithContentDescription("New since you last looked").assertDoesNotExist()
    }

    @Test
    fun `marks the shown kind`() {
        show(kind = TimelineKind.Federated)
        compose.onNodeWithContentDescription("home").assertIsNotSelected()
        compose.onNodeWithContentDescription("fediverse").assertIsSelected()
    }

    @Test
    fun `selects the kind that was tapped`() {
        show()
        compose.onNodeWithContentDescription("local").performClick()
        compose.onNodeWithContentDescription("fediverse").performClick()
        compose.onNodeWithContentDescription("home").performClick()
        assertEquals(listOf(TimelineKind.Local, TimelineKind.Federated, TimelineKind.Home), selected)
    }

    @Test
    @Config(qualifiers = "w480dp-h800dp")
    fun `offers the reader's lists after the timelines`() {
        show(lists = twoLists)
        compose.onNodeWithContentDescription("friends").assertIsDisplayed()
        compose.onNodeWithContentDescription("music").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `a list button shows its title as text`() {
        show(lists = twoLists)
        compose.onNodeWithText("friends", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("friends").assertHasClickAction()
    }

    @Test
    @Config(qualifiers = "w480dp-h800dp")
    fun `shows a list as the shown timeline in the switcher`() {
        show(kind = TimelineKind.List("7", "friends"), lists = twoLists)
        compose.onNodeWithContentDescription("friends").assertIsSelected()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `scrolls the switcher sideways to the last list`() {
        show(lists = twoLists)
        compose.onNodeWithContentDescription("music").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `selecting a list reports it`() {
        show(lists = twoLists)
        compose.onNodeWithContentDescription("friends").performScrollTo().performClick()
        assertEquals(listOf<TimelineKind>(TimelineKind.List("7", "friends")), selected)
    }

    @Test
    fun `highlights the shown list`() {
        show(kind = TimelineKind.List("7", "renamed"), lists = twoLists)
        compose.onNodeWithContentDescription("friends").assertIsSelected()
        compose.onNodeWithContentDescription("music").assertIsNotSelected()
        compose.onNodeWithContentDescription("home").assertIsNotSelected()
    }

    @Test
    @Config(qualifiers = "w480dp-h800dp")
    fun `offers list management on a switchable timeline`() {
        var opens = 0
        show(onOpenLists = { opens++ })
        compose.onNodeWithContentDescription("edit lists").performScrollTo().assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("edit lists").performClick()
        assertEquals(1, opens)
    }

    @Test
    fun `offers no list management without the callback`() {
        show()
        compose.onNodeWithContentDescription("edit lists").assertDoesNotExist()
    }

    @Test
    fun `offers no list management on a hashtag`() {
        show(kind = TimelineKind.Hashtag("wired"), onOpenLists = {})
        compose.onNodeWithContentDescription("edit lists").assertDoesNotExist()
    }

    @Test
    fun `shows the tag instead of the switcher for a hashtag`() {
        show(kind = TimelineKind.Hashtag("wired"))
        compose.onNodeWithText("> #wired").assertIsDisplayed()
        compose.onNodeWithContentDescription("home").assertDoesNotExist()
        compose.onNodeWithContentDescription("local").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `bookmarks have a heading and no switcher`() {
        show(kind = TimelineKind.Bookmarks)
        compose.onNodeWithText("> bookmarks").assertIsDisplayed()
        compose.onNodeWithText("[home]").assertDoesNotExist()
        compose.onNodeWithContentDescription("home").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `passes an action together with its post`() {
        show()
        compose.onNodeWithText("Hello timeline 2").performClick()
        assertEquals<List<Pair<String, PostAction>>>(listOf("2" to PostAction.OpenThread), performed)
    }

    @Test
    fun `opens the composer from the floating button`() {
        show()
        compose.onNodeWithContentDescription("post").performClick()
        assertEquals(1, composes)
    }

    @Test
    fun `offers no scrobble unless told the server keeps listens`() {
        compose.setContent {
            val items = flowOf(PagingData.from(listOf(TimelineFixtures.post("1")))).collectAsLazyPagingItems()
            WiredTheme(ThemeName.Wired) {
                TimelineScreen(
                    state = TimelineUiState(kind = TimelineKind.Home),
                    posts = items,
                    now = TimelineFixtures.now,
                    actions = actions,
                    snackbar = remember { SnackbarHostState() },
                )
            }
        }
        compose.onNodeWithContentDescription("post").performTouchInput { longClick() }
        compose.onNodeWithText("scrobble").assertDoesNotExist()
    }

    @Test
    fun `a long press on the pencil offers a scrobble where the server keeps listens`() {
        show(isScrobbleAvailable = true)
        compose.onNodeWithContentDescription("post").performTouchInput { longClick() }
        compose.onNodeWithText("scrobble").performClick()
        assertEquals(1, scrobbles)
        assertEquals(0, composes)
        compose.onNodeWithText("scrobble").assertDoesNotExist()
    }

    @Test
    fun `the pencil names its long press for screen readers`() {
        show(isScrobbleAvailable = true)
        compose.onNodeWithContentDescription("post").assert(
            SemanticsMatcher("long click is labelled 'more ways to post'") {
                it.config.getOrNull(SemanticsActions.OnLongClick)?.label == "more ways to post"
            },
        )
    }

    @Test
    fun `without listens a long press offers nothing`() {
        show(isScrobbleAvailable = false)
        compose.onNodeWithContentDescription("post").performTouchInput { longClick() }
        compose.onNodeWithText("scrobble").assertDoesNotExist()
    }

    @Test
    fun `scrolls the last post clear of the floating button`() {
        val posts = List(MANY_POSTS) { TimelineFixtures.post("${it + 1}") }
        show(posts = posts)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(MANY_POSTS)
        val lastBookmark = compose.onAllNodesWithContentDescription("bookmark").onLast()
        lastBookmark.assertIsDisplayed()
        val bookmark = lastBookmark.getBoundsInRoot()
        val button = compose.onNodeWithContentDescription("post").getBoundsInRoot()
        assertTrue(bookmark.bottom <= button.top, "bookmark ends ${bookmark.bottom}, button starts ${button.top}")
    }

    @Test
    fun `shows no empty message while the list refreshes`() {
        show(posts = emptyList(), refresh = LoadState.Loading)
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }

    @Test
    fun `shows a message in the snackbar`() {
        show(message = "that did not work")
        compose.onNodeWithText("that did not work").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `offers the new posts at the top and shows them when tapped`() {
        show(newCount = 3)
        compose.onNodeWithContentDescription("3 new").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("3 new").performClick()
        assertEquals(1, shows)
    }

    @Test
    fun `offers nothing when no post is new`() {
        show(newCount = 0)
        compose.onNodeWithContentDescription("0 new").assertDoesNotExist()
        compose.onNodeWithText("[0 new]").assertDoesNotExist()
    }

    private fun filteredAtHome(): Post {
        val filter =
            PostFilter(id = "f1", title = "spoilers", action = FilterAction.Warn, contexts = setOf(FilterContext.Home))
        return TimelineFixtures.post("1").copy(filters = listOf(filter))
    }

    @Test
    fun `collapses a home post a filter matches`() {
        show(kind = TimelineKind.Home, posts = listOf(filteredAtHome()))
        compose.onNodeWithText("filtered: spoilers").assertIsDisplayed()
        compose.onNodeWithText("Hello timeline 1").assertDoesNotExist()
    }

    @Test
    fun `does not collapse it on a public timeline`() {
        show(kind = TimelineKind.Local, posts = listOf(filteredAtHome()))
        compose.onNodeWithText("Hello timeline 1").assertIsDisplayed()
        compose.onNodeWithText("filtered: spoilers").assertDoesNotExist()
    }
}
