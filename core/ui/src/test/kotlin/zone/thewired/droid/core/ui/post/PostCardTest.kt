package zone.thewired.droid.core.ui.post

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Quote
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PostCardTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions = mutableListOf<PostAction>()

    private fun show(
        post: Post = PostFixtures.post(),
        areAvatarsShown: Boolean = true,
        isMediaShown: Boolean = true,
        filterContext: FilterContext? = null,
        areActionsShown: Boolean = true,
    ) {
        compose.setContent {
            WiredTheme {
                PostCard(
                    post = post,
                    now = PostFixtures.now,
                    onAction = { actions += it },
                    areAvatarsShown = areAvatarsShown,
                    isMediaShown = isMediaShown,
                    filterContext = filterContext,
                    areActionsShown = areActionsShown,
                )
            }
        }
    }

    private fun filtered(action: FilterAction): Post =
        PostFixtures.post().copy(filters = listOf(PostFixtures.filter(action)))

    @Test
    fun `shows a filtered post in full without a context`() {
        show(filtered(FilterAction.Warn))

        compose.onNodeWithText("Plain body", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("filtered: spoilers", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `collapses a post a warning filter matches`() {
        show(filtered(FilterAction.Warn), filterContext = FilterContext.Home)

        compose.onNodeWithText("filtered: spoilers", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Plain body", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `shows a collapsed post on request`() {
        show(filtered(FilterAction.Warn), filterContext = FilterContext.Home)

        compose.onNodeWithContentDescription("show").performClick()

        compose.onNodeWithText("Plain body", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("filtered: spoilers", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `hides a post a hiding filter matches`() {
        show(filtered(FilterAction.Hide), filterContext = FilterContext.Home)

        compose.onNodeWithText("Plain body", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("filtered:", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `ignores filters for other contexts`() {
        show(filtered(FilterAction.Warn), filterContext = FilterContext.Public)

        compose.onNodeWithText("Plain body", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `shows the author, the handle, the age and the body`() {
        show()

        compose.onNodeWithText("Lain", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("@lain@wired.test", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("5m", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Plain body", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `marks an edited post`() {
        show(SampleData.post())

        compose.onNodeWithText("edited", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `leaves an unedited post unmarked`() {
        show(SampleData.post().copy(editedAt = null))

        compose.onNodeWithText("edited", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `shows the handle when the author has no display name`() {
        show(PostFixtures.post().copy(author = PostFixtures.nameless))

        compose.onAllNodesWithText("@bot@wired.test", useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun `each action button sends its action`() {
        show()

        compose.onNodeWithContentDescription("reply 2").performClick()
        compose.onNodeWithContentDescription("boost 3").performClick()
        compose.onNodeWithContentDescription("favourite 4").performClick()
        compose.onNodeWithContentDescription("bookmark").performClick()

        assertEquals(
            listOf(PostAction.Reply, PostAction.ToggleBoost, PostAction.ToggleFavourite, PostAction.ToggleBookmark),
            actions,
        )
    }

    @Test
    fun `marks the buttons the reader already used`() {
        show(PostFixtures.post().copy(isBoosted = true, isFavourited = true, isBookmarked = true))

        compose.onNodeWithContentDescription("boost 3").assertIsSelected()
        compose.onNodeWithContentDescription("favourite 4").assertIsSelected()
        compose.onNodeWithContentDescription("bookmark").assertIsSelected()
    }

    @Test
    fun `clicking the card opens the thread`() {
        show()

        compose.onNodeWithText("Plain body", useUnmergedTree = true).performClick()

        assertEquals(listOf<PostAction>(PostAction.OpenThread), actions)
    }

    @Test
    fun `a preview hides the actions and the reactions`() {
        show(PostFixtures.post().copy(reactions = PostFixtures.reactions()), areActionsShown = false)

        listOf("reply", "boost", "favourite", "bookmark").forEach { action ->
            compose.onNodeWithContentDescription(action, substring = true).assertDoesNotExist()
        }
        compose.onNodeWithContentDescription("🔥, 3").assertDoesNotExist()
        compose.onNodeWithText("Plain body", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `a preview cannot be tapped`() {
        show(areActionsShown = false)

        compose.onNodeWithText("Plain body", useUnmergedTree = true).performClick()

        assertEquals(emptyList(), actions)
    }

    @Test
    fun `clicking the avatar opens the author`() {
        show()

        compose.onNodeWithContentDescription("Lain").performClick()

        assertEquals(listOf<PostAction>(PostAction.OpenAuthor(PostFixtures.lain)), actions)
    }

    @Test
    fun `hides the avatar when avatars are off`() {
        show(areAvatarsShown = false)

        compose.onNodeWithContentDescription("Lain").assertDoesNotExist()
        compose.onNodeWithText("Lain", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `clicking the name opens the author`() {
        show()

        compose.onNodeWithText("Lain", useUnmergedTree = true).performClick()

        assertEquals(listOf<PostAction>(PostAction.OpenAuthor(PostFixtures.lain)), actions)
    }

    @Test
    fun `clicking the handle opens the author`() {
        show()

        compose.onNodeWithText(PostFixtures.lain.handle.toString(), useUnmergedTree = true).performClick()

        assertEquals(listOf<PostAction>(PostAction.OpenAuthor(PostFixtures.lain)), actions)
    }

    @Test
    fun `opens the author by name when avatars are off`() {
        show(areAvatarsShown = false)

        compose.onNodeWithText("Lain", useUnmergedTree = true).performClick()

        assertEquals(listOf<PostAction>(PostAction.OpenAuthor(PostFixtures.lain)), actions)
    }

    @Test
    fun `clicking the boost line opens the booster`() {
        show(PostFixtures.boosted(PostFixtures.lain))

        compose.onNodeWithText("↻ Lain boosted", useUnmergedTree = true).performClick()

        assertEquals(listOf<PostAction>(PostAction.OpenAuthor(PostFixtures.lain)), actions)
    }

    @Test
    fun `clicking a link in the body opens it`() {
        show(PostFixtures.post().copy(content = """<p>See <a href="https://x.example/p">this page</a></p>"""))

        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()

        assertEquals(listOf<PostAction>(PostAction.OpenLink(RichLink.Url("https://x.example/p"))), actions)
    }

    @Test
    fun `says who boosted the post`() {
        show(PostFixtures.boosted(PostFixtures.lain))

        compose.onNodeWithText("↻ Lain boosted", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `says whom a reply answers`() {
        show(PostFixtures.post().copy(replyToId = "p0", replyTo = Handle(user = "bob", host = "far.example")))

        compose.onNodeWithText("↳ replying to @bob@far.example", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `says a post is a reply even when the target is unknown`() {
        show(PostFixtures.post().copy(replyToId = "p0", replyTo = null))

        compose.onNodeWithText("↳ replying to a post", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `a post that is not a reply has no reply line`() {
        show()

        compose.onNodeWithText("replying", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `draws a custom emoji in the author name as an image`() {
        show(PostFixtures.post().copy(author = PostFixtures.erin))

        compose.onNodeWithContentDescription(":blob-cat:", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `draws a custom emoji in the booster name as an image`() {
        show(PostFixtures.boosted(PostFixtures.erin))

        compose.onNodeWithContentDescription(":blob-cat:", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `names the booster by handle when the display name is blank`() {
        show(PostFixtures.boosted())

        compose.onNodeWithText("↻ @bot@wired.test boosted", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `hides a post behind its content warning until the reader shows it`() {
        show(
            PostFixtures.post().copy(
                spoilerText = "spoilers",
                media = PostFixtures.media(1),
                poll = PostFixtures.poll(),
            ),
        )

        compose.onNodeWithText("spoilers", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Plain body", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("pic 0").assertDoesNotExist()
        compose.onNodeWithText("alpha").assertDoesNotExist()

        compose.onNodeWithContentDescription("show").performClick()

        compose.onNodeWithText("Plain body", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("pic 0").assertIsDisplayed()
        compose.onNodeWithText("alpha").assertIsDisplayed()

        compose.onNodeWithContentDescription("hide").performClick()

        compose.onNodeWithText("Plain body", useUnmergedTree = true).assertDoesNotExist()
        assertEquals(emptyList(), actions)
    }

    @Test
    fun `shows no content warning for a blank one`() {
        show(PostFixtures.post().copy(spoilerText = "  "))

        compose.onNodeWithContentDescription("show").assertDoesNotExist()
        compose.onNodeWithText("Plain body", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `shows at most four thumbnails and opens the one clicked`() {
        show(PostFixtures.post().copy(media = PostFixtures.media(5)))

        compose.onNodeWithContentDescription("pic 4").assertDoesNotExist()
        compose.onNodeWithContentDescription("pic 1").performClick()

        assertEquals(listOf<PostAction>(PostAction.OpenMedia(1)), actions)
    }

    @Test
    fun `a long press on a thumbnail offers to save it`() {
        show(PostFixtures.post().copy(media = PostFixtures.media(2)))

        compose.onNodeWithContentDescription("pic 0").performTouchInput { longClick() }
        compose.onNodeWithText("save").assertIsDisplayed()
        compose.onNodeWithText("save").performClick()

        assertEquals(listOf<PostAction>(PostAction.SaveMedia(0)), actions)
        compose.onNodeWithText("share").assertDoesNotExist()
    }

    @Test
    fun `covers sensitive media`() {
        show(PostFixtures.post().copy(isSensitive = true, media = PostFixtures.media(2)))

        compose.onAllNodesWithText("sensitive · tap to show").assertCountEquals(2)
    }

    @Test
    fun `offers one button instead of hidden media`() {
        show(PostFixtures.post().copy(media = PostFixtures.media(3)), isMediaShown = false)

        compose.onNodeWithContentDescription("pic 0").assertDoesNotExist()
        compose.onNodeWithContentDescription("media hidden: 3").performClick()

        assertEquals(listOf<PostAction>(PostAction.OpenMedia(0)), actions)
    }

    @Test
    fun `shows no media button for a post without media`() {
        show(isMediaShown = false)

        compose.onAllNodesWithText("media hidden", substring = true).assertCountEquals(0)
    }

    @Test
    fun `disables boosting for a direct post`() {
        show(PostFixtures.post().copy(visibility = Visibility.Direct))
        compose.onNodeWithContentDescription("boost 3").assertIsNotEnabled()
    }

    @Test
    fun `disables boosting for a followers only post`() {
        show(PostFixtures.post().copy(visibility = Visibility.FollowersOnly))
        compose.onNodeWithContentDescription("boost 3").assertIsNotEnabled().performClick()

        assertEquals(emptyList(), actions)
    }

    @Test
    fun `allows boosting every other visibility`() {
        show(PostFixtures.post().copy(visibility = Visibility.Unlisted))

        compose.onNodeWithContentDescription("boost 3").assertIsEnabled()
    }

    @Test
    fun `shows the reactions with their counts`() {
        show(PostFixtures.post().copy(reactions = PostFixtures.reactions()))

        compose.onNodeWithContentDescription("🔥, 3").assertIsDisplayed()
        compose.onNodeWithContentDescription("👍, 1").assertIsDisplayed()
    }

    @Test
    fun `shows the quoted post inside a quoting post`() {
        show(PostFixtures.quoting(Quote.Shown(PostFixtures.quoted())))

        compose.onNodeWithText("Quoted body", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("quoting Erin :blob-cat:").assertExists()
    }

    @Test
    fun `shows no quote block for a post that quotes nothing`() {
        show()

        compose.onNodeWithText("Quoted body", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("the quoted post was removed", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `hides the fallback line and the card of the quoted post when the quote is shown`() {
        show(PostFixtures.quoteFallback().copy(quote = Quote.Shown(PostFixtures.quoted())))

        compose.onNodeWithText("Not only have the markets been rigged", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("RE:", substring = true, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("detroitriotcity.com", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("Quoted body", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `keeps the fallback link but not the card when the quote was removed`() {
        show(PostFixtures.quoteFallback().copy(quote = Quote.Removed))

        compose.onNodeWithText("RE:", substring = true, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("detroitriotcity.com", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `keeps the card of a post that quotes nothing`() {
        show(PostFixtures.quoteFallback())

        compose.onNodeWithText("detroitriotcity.com", useUnmergedTree = true).assertIsDisplayed()
    }
}
