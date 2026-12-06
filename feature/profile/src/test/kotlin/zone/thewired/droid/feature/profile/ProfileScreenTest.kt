package zone.thewired.droid.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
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
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.PostFilter
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ProfileScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var follows = 0
    private var edits = 0
    private val messaged = mutableListOf<String>()
    private val mentioned = mutableListOf<String>()
    private var listenOpens = 0
    private val followLists = mutableListOf<FollowListKind>()
    private var retries = 0
    private var refreshes = 0
    private val links = mutableListOf<RichLink>()
    private val performed = mutableListOf<Pair<String, PostAction>>()

    private val actions =
        ProfileActions(
            onToggleFollow = { follows++ },
            onToggleMute = {},
            onToggleBlock = {},
            onEditProfile = { edits++ },
            onMessage = { messaged += it },
            onMention = { mentioned += it },
            onOpenListens = { listenOpens++ },
            onOpenFollowList = { followLists += it },
            onAction = { post, action -> performed += post.id to action },
            onRetry = { retries++ },
            onRefresh = { refreshes++ },
            onSelectFilter = {},
            onLinkClick = { links += it },
        )

    private fun show(
        header: ProfileHeaderState,
        posts: List<Post> = listOf(ProfileFixtures.post("1"), ProfileFixtures.post("2")),
        message: String? = null,
    ) {
        val states =
            LoadStates(
                refresh = LoadState.NotLoading(endOfPaginationReached = false),
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = LoadState.NotLoading(endOfPaginationReached = true),
            )
        compose.setContent {
            val items = flowOf(PagingData.from(posts, states)).collectAsLazyPagingItems()
            val snackbar = remember { SnackbarHostState() }
            message?.let { LaunchedEffect(it) { snackbar.showSnackbar(it) } }
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    ProfileScreen(
                        header = header,
                        posts = items,
                        now = ProfileFixtures.now,
                        actions = actions,
                        snackbar = snackbar,
                    )
                }
            }
        }
    }

    private fun other(
        relationship: Relationship = ProfileFixtures.relationship(),
        profile: Profile = ProfileFixtures.profile(),
        isFollowBusy: Boolean = false,
    ) = ProfileHeaderState.Loaded(
        profile = profile,
        relationship = relationship,
        isSelf = false,
        isFollowBusy = isFollowBusy,
    )

    @Test
    fun `shows the names, the bio, the counts and an edit button of the own profile without a follow button`() {
        val own =
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile(),
                relationship = null,
                isSelf = true,
                isFollowBusy = false,
            )
        show(own)
        compose.onAllNodesWithText("Lain").onFirst().assertIsDisplayed()
        compose.onAllNodesWithText("@lain@example.com").onFirst().assertIsDisplayed()
        compose.onNodeWithText("Present day, present time").assertIsDisplayed()
        compose.onNodeWithText("10 posts").assertIsDisplayed()
        compose.onNodeWithText("relationship").assertDoesNotExist()
        compose.onNodeWithContentDescription("neither of you follows the other").assertDoesNotExist()
        compose.onNodeWithContentDescription("edit profile").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `opens the editor from the own profile`() {
        show(
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile(),
                relationship = null,
                isSelf = true,
                isFollowBusy = false,
            ),
        )
        compose.onNodeWithContentDescription("edit profile").performClick()
        assertEquals(1, edits)
        assertEquals(0, follows)
    }

    @Test
    fun `does not offer to edit the profile of another account`() {
        show(other())
        compose.onNodeWithContentDescription("neither of you follows the other").assertIsDisplayed()
        compose.onNodeWithContentDescription("edit profile").assertDoesNotExist()
    }

    @Test
    fun `the following count opens the follows`() {
        show(other())
        compose.onNodeWithText("20 following").assertHasClickAction().performClick()
        assertEquals(listOf(FollowListKind.Following), followLists)
    }

    @Test
    fun `the followers count opens the followers`() {
        show(other())
        compose.onNodeWithText("30 followers").assertHasClickAction().performClick()
        assertEquals(listOf(FollowListKind.Followers), followLists)
    }

    @Test
    fun `the posts count is not clickable`() {
        show(other())
        compose.onNodeWithText("10 posts").assertHasNoClickAction()
    }

    @Test
    fun `offers to message another account`() {
        show(other())
        compose.onNodeWithContentDescription("message").assertIsDisplayed().performClick()
        assertEquals(listOf("@lain@example.com"), messaged)
        assertEquals(0, follows)
    }

    @Test
    fun `offers no message on the own profile`() {
        show(
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile(),
                relationship = null,
                isSelf = true,
                isFollowBusy = false,
            ),
        )
        compose.onNodeWithContentDescription("message").assertDoesNotExist()
    }

    @Test
    fun `offers to mention another account`() {
        show(other())
        compose.onNodeWithContentDescription("mention").assertIsDisplayed().performClick()
        assertEquals(listOf("@lain@example.com"), mentioned)
        assertEquals(emptyList(), messaged)
        assertEquals(0, follows)
    }

    @Test
    fun `offers no mention on the own profile`() {
        show(
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile(),
                relationship = null,
                isSelf = true,
                isFollowBusy = false,
            ),
        )
        compose.onNodeWithContentDescription("mention").assertDoesNotExist()
    }

    @Test
    fun `opens the account's web page in the browser`() {
        show(
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile().copy(url = "https://x.example/@lain"),
                relationship = null,
                isSelf = false,
                isFollowBusy = false,
            ),
        )
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("open in browser").performClick()
        assertEquals<List<RichLink>>(listOf(RichLink.Url("https://x.example/@lain")), links)
    }

    @Test
    fun `offers no browser button without a web address`() {
        show(
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile().copy(url = null),
                relationship = null,
                isSelf = false,
                isFollowBusy = false,
            ),
        )
        compose.onNodeWithContentDescription("open in browser").assertDoesNotExist()
    }

    @Test
    fun `shows the latest listens and opens one with a link`() {
        val listens =
            listOf(
                SampleData.scrobble("s1", "Duvet").copy(artist = "bôa", externalLink = "https://x.example/duvet"),
                SampleData.scrobble("s2", "Untitled").copy(artist = null),
            )
        show(other().copy(listens = listens))
        compose.onNodeWithText("recent listens").assertIsDisplayed()
        compose.onNodeWithText("♪ Duvet by bôa").assertIsDisplayed()
        compose.onNodeWithText("♪ Untitled").assertIsDisplayed().assert(hasClickAction().not())
        compose.onRoot().captureRoboImage()
        compose.onNodeWithText("♪ Duvet by bôa").performClick()
        assertEquals<List<RichLink>>(listOf(RichLink.Url("https://x.example/duvet")), links)
    }

    @Test
    fun `shows every listen behind a button`() {
        val listens = listOf(SampleData.scrobble("s1", "Duvet"), SampleData.scrobble("s2", "Untitled"))
        show(other().copy(listens = listens))
        compose
            .onNodeWithText("[all listens]")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, listenOpens)
    }

    @Test
    fun `shows no listen heading without listens`() {
        show(other())
        compose.onNodeWithText("recent listens").assertDoesNotExist()
        compose.onNodeWithText("[all listens]").assertDoesNotExist()
    }

    @Test
    fun `offers to follow an account that is not followed`() {
        show(other())
        compose.onNodeWithText("relationship").assertIsDisplayed()
        compose.onNodeWithContentDescription("neither of you follows the other").performClick()
        compose.onNodeWithText("follow").assertIsDisplayed().performClick()
        assertEquals(1, follows)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows an account that is followed as lit`() {
        show(other(ProfileFixtures.relationship(isFollowing = true)))
        compose
            .onNodeWithContentDescription("you follow them; they don’t follow you")
            .assertIsDisplayed()
            .assertIsSelected()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows that a follow request waits and takes it back from the menu`() {
        show(other(ProfileFixtures.relationship(isRequested = true)))
        compose.onNodeWithContentDescription("you asked to follow them; no answer yet").performClick()
        compose.onNodeWithText("cancel follow request").performClick()
        assertEquals(1, follows)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows that the account follows the reader`() {
        show(other(ProfileFixtures.relationship(isFollowedBy = true)))
        compose.onNodeWithContentDescription("they follow you; you don’t follow them").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `disables the follow button while the request waits`() {
        show(other(isFollowBusy = true))
        compose.onNodeWithContentDescription("neither of you follows the other").assertIsNotEnabled().performClick()
        assertEquals(0, follows)
    }

    @Test
    fun `shows fields as rows and marks the verified ones`() {
        val fields =
            listOf(
                ProfileFixtures.field(name = "web", value = "<p>example.com</p>", isVerified = true),
                ProfileFixtures.field(name = "location", value = "<p>the wired</p>"),
            )
        show(other(profile = ProfileFixtures.profile(fields = fields)))
        compose.onNodeWithText("web").assertIsDisplayed()
        compose.onNodeWithText("example.com").assertIsDisplayed()
        compose.onNodeWithText("location").assertIsDisplayed()
        compose.onNodeWithText("the wired").assertIsDisplayed()
        compose.onAllNodesWithText("✓").assertCountEquals(1)
        compose.onNodeWithContentDescription("verified").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `marks bots and locked accounts`() {
        val author = ProfileFixtures.author(isBot = true, isLocked = true)
        show(other(profile = ProfileFixtures.profile(author = author)))
        compose.onNodeWithText("bot").assertIsDisplayed()
        compose.onNodeWithText("locked").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `marks no bot and no locked account when it is neither`() {
        show(other())
        compose.onNodeWithText("bot").assertDoesNotExist()
        compose.onNodeWithText("locked").assertDoesNotExist()
    }

    @Test
    fun `marks a bot that is not locked`() {
        show(other(profile = ProfileFixtures.profile(author = ProfileFixtures.author(isBot = true))))
        compose.onNodeWithText("bot").assertIsDisplayed()
        compose.onNodeWithText("locked").assertDoesNotExist()
    }

    @Test
    fun `marks a locked account that is not a bot`() {
        show(other(profile = ProfileFixtures.profile(author = ProfileFixtures.author(isLocked = true))))
        compose.onNodeWithText("locked").assertIsDisplayed()
        compose.onNodeWithText("bot").assertDoesNotExist()
    }

    @Test
    fun `shows the handle where the display name is blank`() {
        val author = ProfileFixtures.author(displayName = "")
        show(other(profile = ProfileFixtures.profile(author = author)), posts = emptyList())
        compose.onAllNodesWithText("@lain@example.com").assertCountEquals(2)
    }

    @Test
    fun `draws the header image and the avatar`() {
        val withImages =
            ProfileFixtures.profile(author = ProfileFixtures.author().copy(avatarUrl = "https://example.com/a.png"))
        show(other(profile = withImages.copy(headerUrl = "https://example.com/h.png")))
        compose.onAllNodesWithContentDescription("Lain").onFirst().assertIsDisplayed()
    }

    @Test
    fun `draws custom emoji in the name and in a field name as images`() {
        val wiredcat = CustomEmoji(shortcode = "wiredcat", url = "https://x.example/wiredcat.png")
        val author = ProfileFixtures.author(displayName = "Wanda :wiredcat: Avatar", emojis = listOf(wiredcat))
        val fields = listOf(ProfileFixtures.field(name = "emoji :wiredcat:"))
        show(other(profile = ProfileFixtures.profile(author = author, fields = fields)))
        compose.onAllNodesWithContentDescription(":wiredcat:", useUnmergedTree = true).assertCountEquals(2)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `leaves out an empty bio and no fields`() {
        show(other(profile = ProfileFixtures.profile(note = "")))
        compose.onNodeWithText("Present day, present time").assertDoesNotExist()
        compose.onNodeWithText("10 posts").assertIsDisplayed()
    }

    @Test
    fun `passes a tapped link of the bio and of a field`() {
        val value = """<p>Go <a href="https://x.example/f">there</a></p>"""
        val fields = listOf(ProfileFixtures.field(name = "web", value = value))
        val note = """<p>See <a href="https://x.example/p">page</a></p>"""
        show(other(profile = ProfileFixtures.profile(note = note, fields = fields)))
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.onNodeWithText("Go", substring = true, useUnmergedTree = true).performFirstLinkClick()
        assertEquals<List<RichLink>>(
            listOf(RichLink.Url("https://x.example/p"), RichLink.Url("https://x.example/f")),
            links,
        )
    }

    @Test
    fun `shows that the profile loads`() {
        show(ProfileHeaderState.Loading)
        compose.onNodeWithText("loading…").assertIsDisplayed()
        compose.onNodeWithText("Hello profile 1").assertIsDisplayed()
    }

    @Test
    fun `shows the failure of the header and retries on a tap`() {
        show(ProfileHeaderState.Failed(SessionError.NotFound))
        compose.onNodeWithText("couldn’t load profile: not found").assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").performClick()
        assertEquals(1, retries)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `passes an action together with its post`() {
        show(other())
        compose.onNodeWithText("Hello profile 1").performClick()
        assertEquals<List<Pair<String, PostAction>>>(listOf("1" to PostAction.OpenThread), performed)
    }

    @Test
    fun `shows a message in the snackbar`() {
        show(other(), message = "that did not work")
        compose.onNodeWithText("that did not work").assertIsDisplayed()
    }

    @Test
    fun `pulling down asks for a refresh`() {
        show(other())
        compose.onRoot().performTouchInput { swipeDown(startY = top + PULL_START, endY = bottom) }
        compose.runOnIdle { assertEquals(1, refreshes) }
    }

    @Test
    fun `keeps the header while the profile refreshes`() {
        show(other().copy(isRefreshing = true))
        compose.onAllNodesWithText("Lain").onFirst().assertIsDisplayed()
        compose.onNodeWithText("Present day, present time").assertIsDisplayed()
    }

    private fun filtered(action: FilterAction): Post {
        val filter =
            PostFilter(id = "f1", title = "spoilers", action = action, contexts = setOf(FilterContext.Account))
        return ProfileFixtures.post("1").copy(filters = listOf(filter))
    }

    @Test
    fun `collapses a profile post a filter matches`() {
        show(other(), posts = listOf(filtered(FilterAction.Warn)))
        compose.onNodeWithText("filtered: spoilers").assertIsDisplayed()
        compose.onNodeWithText("Hello profile 1").assertDoesNotExist()
    }

    @Test
    fun `hides a profile post a hiding filter matches`() {
        show(other(), posts = listOf(filtered(FilterAction.Hide)))
        compose.onNodeWithText("Hello profile 1").assertDoesNotExist()
        compose.onNodeWithText("filtered:", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Present day, present time").assertIsDisplayed()
    }
}

/** Where a pull starts, below the top edge, so the whole gesture stays inside the screen. */
private const val PULL_START = 100f
