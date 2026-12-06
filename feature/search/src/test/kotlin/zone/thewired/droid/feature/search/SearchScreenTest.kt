package zone.thewired.droid.feature.search

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SearchType
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.list.LocalTabReselections
import zone.thewired.droid.core.ui.post.PostAction
import kotlin.test.Test
import kotlin.test.assertEquals

private const val HINT =
    "search for people by name or @handle, posts by their words, or a #hashtag; " +
        "paste a post’s or profile’s link to open it here"

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp")
class SearchScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val field = TextFieldState()
    private val accounts = mutableListOf<String>()
    private val hashtags = mutableListOf<String>()
    private val performed = mutableListOf<Pair<String, PostAction>>()
    private var retries = 0
    private var refreshes = 0
    private var searches = 0
    private val picked = mutableListOf<SearchTab>()
    private val asked = mutableListOf<SearchType>()
    private val reselections = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val unfound = Handle(user = "mint", host = "ryona.agency")
    private val unfoundText = "your server couldn’t find @mint@ryona.agency. its server may be down or unreachable."

    private val actions =
        SearchActions(
            onOpenAccount = { accounts += it },
            onOpenHashtag = { hashtags += it },
            onAction = { post: Post, action -> performed += post.id to action },
            onRetry = { retries++ },
            onRefresh = { refreshes++ },
            onSearch = { searches++ },
            onSelectTab = { picked += it },
            onLoadMore = { asked += it },
        )

    /** Results that may have more posts, with the next page [loading] or failed with [error]. */
    private fun fullPosts(
        loading: SearchType? = null,
        error: SessionError? = null,
    ) = SearchUiState.Results(
        results = SearchFixtures.results(),
        moreTypes = setOf(SearchType.Posts),
        loadingType = loading,
        moreError = error,
    )

    private fun show(
        state: SearchUiState,
        query: String = "",
        tab: SearchTab = SearchTab.All,
    ) {
        field.setTextAndPlaceCursorAtEnd(query)
        compose.setContent {
            CompositionLocalProvider(LocalTabReselections provides reselections) {
                WiredTheme(ThemeName.Wired) {
                    SearchScreen(
                        query = field,
                        state = state,
                        tab = tab,
                        now = SearchFixtures.now,
                        actions = actions,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    @Test
    fun `tapping the tab again asks for a refresh`() {
        show(SearchUiState.Results(SearchFixtures.results()), query = "lain")
        compose.runOnIdle { reselections.tryEmit(Unit) }
        compose.waitForIdle()
        assertEquals(1, refreshes)
    }

    @Test
    fun `starts with its header`() {
        show(SearchUiState.Idle)
        compose.onNodeWithText("> search").assertIsDisplayed()
    }

    @Test
    fun `shows the field and a hint of what to try while idle`() {
        show(SearchUiState.Idle)
        compose.onNodeWithText("accounts, #tags, posts…").assertIsDisplayed()
        compose.onNodeWithText(HINT).assertIsDisplayed()
        compose.onNodeWithText("no results").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows the query in the field`() {
        show(SearchUiState.Idle, query = "cats")
        compose.onNodeWithText("cats").assertIsDisplayed()
        compose.onNodeWithText("accounts, #tags, posts…").assertDoesNotExist()
    }

    @Test
    fun `keeps exactly what is typed in the field`() {
        show(SearchUiState.Idle)
        compose.onNode(hasSetTextAction()).performTextInput("wired1.test")
        assertEquals("wired1.test", field.text.toString())
        compose.onNodeWithText("wired1.test").assertIsDisplayed()
    }

    @Test
    fun `accepts the keyboard's search key`() {
        show(SearchUiState.Idle, query = "cats")
        compose.onNode(hasSetTextAction()).performImeAction()
        assertEquals("cats", field.text.toString())
        assertEquals(1, searches)
    }

    @Test
    fun `shows the tabs above results`() {
        show(SearchUiState.Results(SearchFixtures.results()), query = "lain")
        listOf("[all]", "[accounts]", "[hashtags]", "[posts]").forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `shows no tabs while idle`() {
        show(SearchUiState.Idle)
        listOf("[all]", "[accounts]", "[hashtags]", "[posts]").forEach {
            compose.onNodeWithText(it).assertDoesNotExist()
        }
    }

    @Test
    fun `reports the picked tab`() {
        show(SearchUiState.Results(SearchFixtures.results()), query = "lain")
        compose.onNodeWithText("[posts]").performScrollTo().performClick()
        assertEquals(listOf(SearchTab.Posts), picked)
    }

    @Test
    fun `the accounts tab shows only accounts`() {
        show(SearchUiState.Results(SearchFixtures.results()), query = "lain", tab = SearchTab.Accounts)
        compose.onNodeWithText("Lain 1").assertIsDisplayed()
        compose.onNodeWithText("#wired").assertDoesNotExist()
        compose.onNodeWithText("Hello search 1").assertDoesNotExist()
    }

    @Test
    fun `the hashtags tab shows only hashtags`() {
        show(SearchUiState.Results(SearchFixtures.results()), query = "lain", tab = SearchTab.Hashtags)
        compose.onNodeWithText("#wired").assertIsDisplayed()
        compose.onNodeWithText("Lain 1").assertDoesNotExist()
        compose.onNodeWithText("Hello search 1").assertDoesNotExist()
    }

    @Test
    fun `says so when the picked tab found nothing`() {
        val onlyAccounts = SearchFixtures.nothing().copy(accounts = listOf(SearchFixtures.account()))
        show(SearchUiState.Results(onlyAccounts), query = "lain", tab = SearchTab.Posts)
        compose.onNodeWithText("no results").assertIsDisplayed()
        compose.onNodeWithText("Lain 1").assertDoesNotExist()
    }

    @Test
    fun `offers more under a full tab`() {
        show(fullPosts(), query = "lain", tab = SearchTab.Posts)
        compose.onNodeWithText("[more]").performClick()
        assertEquals(listOf(SearchType.Posts), asked)
    }

    @Test
    fun `offers no more under all`() {
        show(fullPosts(), query = "lain")
        compose.onNodeWithText("[more]").assertDoesNotExist()
    }

    @Test
    fun `offers no more under a tab that has no more`() {
        show(fullPosts(), query = "lain", tab = SearchTab.Accounts)
        compose.onNodeWithText("[more]").assertDoesNotExist()
    }

    @Test
    fun `shows progress while more loads`() {
        show(fullPosts(loading = SearchType.Posts), query = "lain", tab = SearchTab.Posts)
        compose.onNodeWithText("[more]").assertDoesNotExist()
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
    }

    @Test
    fun `says why more failed and retries`() {
        show(fullPosts(error = SessionError.NotFound), query = "lain", tab = SearchTab.Posts)
        compose.onNodeWithText("[more]").assertDoesNotExist()
        compose.onNodeWithText("couldn’t load: not found").assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").performClick()
        assertEquals(listOf(SearchType.Posts), asked)
    }

    @Test
    fun `shows no results or errors while searching`() {
        show(SearchUiState.Searching, query = "cats")
        compose.onNodeWithText(HINT).assertDoesNotExist()
        compose.onNodeWithText("no results").assertDoesNotExist()
        compose.onNodeWithText("accounts, #tags, posts…").assertDoesNotExist()
    }

    @Test
    fun `shows accounts, hashtags and posts under their headings`() {
        show(SearchUiState.Results(SearchFixtures.results()), query = "lain")
        compose.onNodeWithText(HINT).assertDoesNotExist()
        compose.onNodeWithText("> accounts").assertIsDisplayed()
        compose.onNodeWithText("Lain 1").assertIsDisplayed()
        compose.onNodeWithText("@user1@example.com").assertIsDisplayed()
        compose.onNodeWithText("> hashtags").assertIsDisplayed()
        compose.onNodeWithText("#wired").assertIsDisplayed()
        compose.onNodeWithText("#lain").assertIsDisplayed()
        compose.onNodeWithText("> posts").assertIsDisplayed()
        compose.onNodeWithText("Hello search 1").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws a custom emoji in an account's name as an image`() {
        val erin = SearchFixtures.account(name = "Erin :blob-cat:", emojis = listOf(SearchFixtures.blobCat))
        show(SearchUiState.Results(SearchResults(listOf(erin), emptyList(), emptyList())), query = "erin")
        compose.onNodeWithContentDescription(":blob-cat:", useUnmergedTree = true).assertExists()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `leaves out the sections that are empty`() {
        val onlyTags = SearchFixtures.nothing().copy(hashtags = listOf("wired"))
        show(SearchUiState.Results(onlyTags), query = "wired")
        compose.onNodeWithText("> hashtags").assertIsDisplayed()
        compose.onNodeWithText("> accounts").assertDoesNotExist()
        compose.onNodeWithText("> posts").assertDoesNotExist()
        compose.onNodeWithText("no results").assertDoesNotExist()
    }

    @Test
    fun `shows the handle of an account without a name`() {
        val nameless = SearchResults(listOf(SearchFixtures.account(name = "")), emptyList(), emptyList())
        show(SearchUiState.Results(nameless), query = "user")
        compose.onNodeWithText("@user1@example.com").assertIsDisplayed()
    }

    @Test
    fun `opens the account that was tapped`() {
        show(SearchUiState.Results(SearchFixtures.results()), query = "lain")
        compose.onNodeWithText("Lain 1").performClick()
        assertEquals(listOf("1"), accounts)
    }

    @Test
    fun `opens the hashtag that was tapped`() {
        show(SearchUiState.Results(SearchFixtures.results()), query = "lain")
        compose.onNodeWithText("#lain").performClick()
        assertEquals(listOf("lain"), hashtags)
    }

    @Test
    fun `passes an action together with its post`() {
        show(SearchUiState.Results(SearchFixtures.results()), query = "lain")
        compose.onNodeWithText("Hello search 1").performClick()
        assertEquals<List<Pair<String, PostAction>>>(listOf("1" to PostAction.OpenThread), performed)
    }

    @Test
    fun `says so when nothing was found`() {
        show(SearchUiState.Results(SearchFixtures.nothing()), query = "zzz")
        compose.onNodeWithText("no results").assertIsDisplayed()
        compose.onNodeWithText("> accounts").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says why a handle was not found when nothing else was`() {
        show(SearchUiState.Results(SearchFixtures.nothing(), unfoundHandle = unfound), query = "mint@ryona.agency")
        compose.onNodeWithText(unfoundText).assertIsDisplayed()
        compose.onNodeWithText("no results").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says why a handle was not found above the other results`() {
        show(SearchUiState.Results(SearchFixtures.results(), unfoundHandle = unfound), query = "mint@ryona.agency")
        compose.onNodeWithText(unfoundText).assertIsDisplayed()
        compose.onNodeWithText("Lain 1").assertIsDisplayed()
    }

    @Test
    fun `says why a handle was not found under the accounts tab`() {
        show(
            SearchUiState.Results(SearchFixtures.nothing(), unfoundHandle = unfound),
            query = "mint@ryona.agency",
            tab = SearchTab.Accounts,
        )
        compose.onNodeWithText(unfoundText).assertIsDisplayed()
    }

    @Test
    fun `does not say why a handle was not found under posts`() {
        show(
            SearchUiState.Results(SearchFixtures.nothing(), unfoundHandle = unfound),
            query = "mint",
            tab = SearchTab.Posts,
        )
        compose.onNodeWithText(unfoundText).assertDoesNotExist()
        compose.onNodeWithText("no results").assertIsDisplayed()
    }

    @Test
    fun `does not say why a handle was not found under hashtags`() {
        show(
            SearchUiState.Results(SearchFixtures.results(), unfoundHandle = unfound),
            query = "mint",
            tab = SearchTab.Hashtags,
        )
        compose.onNodeWithText(unfoundText).assertDoesNotExist()
        compose.onNodeWithText("#wired").assertIsDisplayed()
    }

    @Test
    fun `shows a failed refresh above the results`() {
        val state = SearchUiState.Results(SearchFixtures.results(), refreshError = SessionError.Network("down"))
        show(state, query = "lain")
        compose.onNodeWithText("couldn’t refresh: network").assertIsDisplayed()
        compose.onNodeWithText("Lain 1").assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").performClick()
        assertEquals(1, refreshes)
    }

    @Test
    fun `pulling down asks for a refresh`() {
        show(SearchUiState.Results(SearchFixtures.results()), query = "lain")
        // From the middle, so the drag does not start on the query field.
        compose.onNode(hasScrollToIndexAction()).performTouchInput { swipeDown(startY = centerY) }
        compose.waitForIdle()
        assertEquals(1, refreshes)
    }

    @Test
    fun `says why the search failed and tries again`() {
        show(SearchUiState.Failed(SessionError.NotFound), query = "cats")
        compose.onNodeWithText("couldn’t load: not found").assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").performClick()
        assertEquals(1, retries)
        compose.onRoot().captureRoboImage()
    }
}
