package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.ConnectedReason
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Quote
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PostCardScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    private fun show(
        post: Post,
        isMediaShown: Boolean = true,
    ) {
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    PostCard(post = post, now = PostFixtures.now, onAction = {}, isMediaShown = isMediaShown)
                }
            }
        }
    }

    private fun capture(
        post: Post,
        isMediaShown: Boolean = true,
    ) {
        show(post = post, isMediaShown = isMediaShown)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws a plain post`() = capture(PostFixtures.post())

    @Test
    fun `a preview without actions`() {
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    PostCard(
                        post = PostFixtures.post().copy(reactions = PostFixtures.reactions()),
                        now = PostFixtures.now,
                        onAction = {},
                        areActionsShown = false,
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws a boosted post`() = capture(PostFixtures.boosted())

    @Test
    fun `draws a reply`() =
        capture(PostFixtures.post().copy(replyToId = "p0", replyTo = Handle(user = "bob", host = "far.example")))

    // The emoji image does not load under Robolectric; the picture shows the space reserved for it.
    @Test
    fun `draws a custom emoji in the author name`() = capture(PostFixtures.post().copy(author = PostFixtures.erin))

    @Test
    fun `draws a custom emoji in the booster name`() = capture(PostFixtures.boosted(PostFixtures.erin))

    @Test
    fun `draws a collapsed content warning`() = capture(PostFixtures.post().copy(spoilerText = "spoilers ahead"))

    @Test
    fun `draws an expanded content warning`() {
        show(PostFixtures.post().copy(spoilerText = "spoilers ahead"))
        compose.onNodeWithContentDescription("show").performClick()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws one image`() = capture(PostFixtures.post().copy(media = PostFixtures.media(1)))

    // New on purpose: the media menu open over a post card's first thumbnail, in the default theme.
    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `draws the media menu open`() {
        show(PostFixtures.post().copy(media = PostFixtures.media(2)))
        compose.onNodeWithContentDescription("pic 0").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithText("save").assertIsDisplayed()
        captureScreenRoboImage()
    }

    @Test
    fun `draws two images`() = capture(PostFixtures.post().copy(media = PostFixtures.media(2)))

    @Test
    fun `draws four images`() = capture(PostFixtures.post().copy(media = PostFixtures.media(4)))

    @Test
    fun `draws hidden media`() = capture(PostFixtures.post().copy(media = PostFixtures.media(3)), isMediaShown = false)

    @Test
    fun `draws an open single choice poll`() = capture(PostFixtures.post().copy(poll = PostFixtures.poll()))

    @Test
    fun `draws an open multiple choice poll`() =
        capture(PostFixtures.post().copy(poll = PostFixtures.poll(isMultipleChoice = true)))

    @Test
    fun `draws a voted poll with counts`() =
        capture(
            PostFixtures.post().copy(
                poll = PostFixtures.poll(counts = listOf(6, 3, 1)).copy(hasVoted = true, ownVotes = listOf(1)),
            ),
        )

    @Test
    fun `draws a closed poll`() =
        capture(PostFixtures.post().copy(poll = PostFixtures.poll(counts = listOf(2, 2, 0)).copy(isExpired = true)))

    @Test
    fun `draws reactions`() = capture(PostFixtures.post().copy(reactions = PostFixtures.reactions()))

    @Test
    fun `draws the react button in every theme`() {
        var theme by mutableStateOf(ThemeName.Wired)
        compose.setContent {
            WiredTheme(theme) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    CompositionLocalProvider(
                        LocalAccountCapabilities provides Capabilities(setOf(Capability.EmojiReactions)),
                    ) {
                        PostCard(post = PostFixtures.post(), now = PostFixtures.now, onAction = {})
                    }
                }
            }
        }
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/PostCardReact_${next.name}.png")
        }
    }

    @Test
    fun `draws the quote button in every theme`() {
        var theme by mutableStateOf(ThemeName.Wired)
        compose.setContent {
            WiredTheme(theme) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    CompositionLocalProvider(
                        LocalAccountCapabilities provides
                            Capabilities(setOf(Capability.EmojiReactions, Capability.QuotePosting)),
                    ) {
                        PostCard(post = PostFixtures.post(), now = PostFixtures.now, onAction = {})
                    }
                }
            }
        }
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/PostCardQuoteButton_${next.name}.png")
        }
    }

    @Test
    fun `draws why a connected post was picked`() =
        capture(
            PostFixtures.post().copy(
                connectedReasons = listOf(ConnectedReason.SocialProof(3), ConnectedReason.Tag("frieren")),
            ),
        )

    @Test
    fun `draws a link card`() = capture(PostFixtures.post().copy(card = PostFixtures.card))

    @Test
    fun `draws a link card without an image`() =
        capture(PostFixtures.post().copy(card = PostFixtures.card.copy(imageUrl = null, imageDescription = null)))

    @Test
    fun `draws a quote post`() = capture(PostFixtures.quoting(Quote.Shown(PostFixtures.quoted())))

    @Test
    fun `draws a quote post without its fallback line and link card`() =
        capture(PostFixtures.quoteFallback().copy(quote = Quote.Shown(PostFixtures.quoted())))

    @Test
    fun `draws a quote of a post with a warning and media`() =
        capture(
            PostFixtures.quoting(
                Quote.Shown(PostFixtures.quoted().copy(spoilerText = "spoilers ahead", media = PostFixtures.media(2))),
            ),
        )

    @Test
    fun `draws a quote that is waiting for approval`() = capture(PostFixtures.quoting(Quote.Pending))

    @Test
    fun `draws a quote that was removed`() = capture(PostFixtures.quoting(Quote.Removed))

    @Test
    fun `draws a quote that is hidden`() = capture(PostFixtures.quoting(Quote.Hidden))

    @Test
    fun `draws every visibility with lit counts in every theme`() {
        var theme by mutableStateOf(ThemeName.Wired)
        val posts =
            listOf(
                Visibility.Public to PostFixtures.post().copy(favouritesCount = 12, boostsCount = 3),
                Visibility.Unlisted to
                    PostFixtures.post().copy(favouritesCount = 0, boostsCount = 0, isFavourited = true),
                Visibility.FollowersOnly to PostFixtures.post().copy(favouritesCount = 1, isBookmarked = true),
                Visibility.LocalOnly to PostFixtures.post().copy(boostsCount = 7, isBoosted = true),
                Visibility.Direct to PostFixtures.post().copy(favouritesCount = 0, boostsCount = 0),
            ).map { (visibility, post) -> post.copy(visibility = visibility) }
        compose.setContent {
            WiredTheme(theme) {
                Column(Modifier.background(WiredTheme.colors.background)) {
                    posts.forEach { PostCard(post = it, now = PostFixtures.now, onAction = {}) }
                }
            }
        }
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/PostCardVisibility_${next.name}.png")
        }
    }

    @Test
    fun `draws counts on every button at 320dp in every theme`() {
        var theme by mutableStateOf(ThemeName.Wired)
        val post =
            PostFixtures.post().copy(
                visibility = Visibility.Public,
                repliesCount = 12,
                boostsCount = 34,
                quotesCount = 5,
                favouritesCount = 56,
            )
        compose.setContent {
            WiredTheme(theme) {
                Box(Modifier.width(320.dp).background(WiredTheme.colors.background)) {
                    CompositionLocalProvider(
                        LocalAccountCapabilities provides
                            Capabilities(setOf(Capability.EmojiReactions, Capability.QuotePosting)),
                    ) {
                        PostCard(post = post, now = PostFixtures.now, onAction = {})
                    }
                }
            }
        }
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/PostCardNarrowCounts_${next.name}.png")
        }
    }
}
