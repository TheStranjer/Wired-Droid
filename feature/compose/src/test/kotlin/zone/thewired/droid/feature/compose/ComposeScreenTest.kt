package zone.thewired.droid.feature.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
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
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.ui.account.LocalCustomEmojis
import zone.thewired.droid.feature.compose.ComposeTestDoubles.now
import zone.thewired.droid.feature.compose.ComposeTestDoubles.target
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComposeScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val picked = mutableListOf<Visibility>()
    private var toggles = 0
    private var markdownToggles = 0
    private var sends = 0
    private var closes = 0
    private val toggled = mutableListOf<Handle>()
    private val lain = Handle("lain", "wired.example")
    private val alice = Handle("alice", "a.example")

    private val actions =
        ComposeActions(
            fields = ComposeFields(text = TextFieldState(), spoiler = TextFieldState()),
            onToggleSpoiler = { toggles++ },
            onToggleMarkdown = { markdownToggles++ },
            onSelectVisibility = { picked += it },
            onToggleRecipient = { toggled += it },
            onSend = { sends++ },
            onDismissSendFailure = {},
            onClose = { closes++ },
            media = ComposeTestDoubles.mediaActions(),
            poll = ComposeTestDoubles.pollActions(),
            reply = ComposeTestDoubles.replyActions(),
        )

    /** The state the screen shows; a test may replace it while the screen is up. */
    private val shown = mutableStateOf(ComposeUiState())

    /** The custom emoji the screen offers. */
    private val emojis = listOf(CustomEmoji(shortcode = "wiredcat", url = "https://x.test/wiredcat.png"))

    private fun show(
        state: ComposeUiState = ComposeUiState(),
        message: String? = null,
    ) {
        shown.value = state
        actions.fields.text.setTextAndPlaceCursorAtEnd(state.text)
        actions.fields.spoiler.setTextAndPlaceCursorAtEnd(state.spoilerText)
        compose.setContent {
            val snackbar = remember { SnackbarHostState() }
            message?.let { LaunchedEffect(it) { snackbar.showSnackbar(it) } }
            WiredTheme(ThemeName.Wired) {
                CompositionLocalProvider(LocalCustomEmojis provides emojis) {
                    Box(Modifier.background(WiredTheme.colors.background)) {
                        ComposeScreen(state = shown.value, now = now, actions = actions, snackbar = snackbar)
                    }
                }
            }
        }
    }

    @Test
    fun `shows an empty composer for a new post`() {
        show()
        compose.onNodeWithText("> new post").assertIsDisplayed()
        compose.onNodeWithText("what’s happening?").assertIsDisplayed()
        compose.onNodeWithText("500").assertIsDisplayed()
        compose.onNodeWithContentDescription("cw").assertIsNotSelected()
        compose.onNodeWithContentDescription("public").assertIsDisplayed()
        compose.onNodeWithContentDescription("send").assertIsNotEnabled()
        compose.onNodeWithContentDescription("close").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `focuses the text so the reader can start typing`() {
        show()
        compose.onAllNodes(hasSetTextAction())[0].assertIsFocused()
    }

    @Test
    fun `shows the typed post under its content warning`() {
        show(ComposeUiState(text = "Hello world", spoilerText = "food", isSpoilerShown = true))
        compose.onNodeWithText("Hello world").assertIsDisplayed()
        compose.onNodeWithText("food").assertIsDisplayed()
        compose.onNodeWithText("content warning").assertIsDisplayed()
        compose.onNodeWithContentDescription("cw").assertIsSelected()
        compose.onNodeWithContentDescription("send").assertIsEnabled()
        compose.onNodeWithText("485").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows how far over the limit the post is`() {
        show(ComposeUiState(text = "123456789", maxCharacters = 5))
        compose.onNodeWithText("-4").assertIsDisplayed()
        compose.onNodeWithContentDescription("send").assertIsNotEnabled()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows the post being answered under the reply heading`() {
        show(ComposeUiState(text = "@lain@wired.example ", replyTo = target(), visibility = Visibility.Unlisted))
        compose.onNodeWithText("> reply").assertIsDisplayed()
        compose.onNodeWithText("Hello target").assertIsDisplayed()
        compose.onNodeWithText("replying to", substring = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("unlisted").assertIsDisplayed()
        compose.onNodeWithContentDescription("reply", substring = true).assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows the account that writes`() {
        show(ComposeUiState(accountHandle = "@lain@wired.example"))
        compose.onNodeWithText("@lain@wired.example").assertIsDisplayed()
        compose.onNodeWithText("> new post").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `lists who an addressed reply goes to`() {
        val addressed = listOf(lain, alice)
        show(ComposeUiState(replyTo = target(), replyRecipients = addressed, addressed = addressed))
        compose
            .onNodeWithText("replying to @lain@wired.example @alice@a.example")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHasClickAction()
        compose.onRoot().captureRoboImage()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `an addressed reply opens its recipients and drops one`() {
        val addressed = listOf(lain, alice)
        show(ComposeUiState(replyTo = target(), replyRecipients = addressed, addressed = addressed))
        openRecipients("replying to @lain@wired.example @alice@a.example")
        compose.onNodeWithText("recipients").assertIsDisplayed()
        recipient("@lain@wired.example").assertIsOn()
        recipient("@alice@a.example").performClick()
        assertEquals(listOf(alice), toggled)
        captureScreenRoboImage()
        compose.onNodeWithText("done").performClick()
        compose.onNodeWithText("recipients").assertDoesNotExist()
    }

    @Test
    fun `an unticked recipient shows unticked`() {
        show(ComposeUiState(replyTo = target(), replyRecipients = listOf(lain, alice), addressed = listOf(lain)))
        openRecipients("replying to @lain@wired.example")
        recipient("@alice@a.example").assertIsOff()
    }

    @Test
    fun `a reply with every recipient dropped says it goes to the post only`() {
        show(ComposeUiState(replyTo = target(), replyRecipients = listOf(lain), addressed = emptyList()))
        compose.onNodeWithText("replying to the post only").performScrollTo().assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    /** Taps the line [summary] that says who the reply goes to. */
    private fun openRecipients(summary: String) {
        compose.onNodeWithText(summary).performScrollTo().performClick()
    }

    /** The tickable row of [handle], apart from the same handle on the post being answered. */
    private fun recipient(handle: String) = compose.onNode(hasText(handle) and isToggleable())

    @Test
    fun `says reply while the post being answered loads`() {
        show(ComposeUiState(isLoadingReply = true))
        compose.onNodeWithText("> reply").assertIsDisplayed()
    }

    @Test
    fun `shows the quoted post under the quote heading`() {
        show(ComposeUiState(text = "look", quoteOf = target()))
        compose.onNodeWithText("> quote").assertIsDisplayed()
        // The tool row may wrap on this narrow screen, which can leave the quote below the fold.
        compose.onNodeWithText("Lain", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Hello target", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says quote while the quoted post loads`() {
        show(ComposeUiState(isLoadingQuote = true))
        compose.onNodeWithText("> quote").assertIsDisplayed()
        compose.onNodeWithContentDescription("send").assertIsNotEnabled()
    }

    @Test
    fun `the edit heading`() {
        var theme by mutableStateOf(ThemeName.Wired)
        val state =
            ComposeUiState(
                text = "Hello world",
                editing = target(),
                visibility = Visibility.Unlisted,
                availableVisibilities = listOf(Visibility.Unlisted),
                attachments =
                    listOf(
                        AttachmentState(
                            localId = "attached:m1",
                            uri = "",
                            mimeType = "image/*",
                            description = "a cat",
                            status = AttachmentStatus.Uploaded("m1"),
                            sentDescription = "a cat",
                        ),
                    ),
            )
        actions.fields.text.setTextAndPlaceCursorAtEnd(state.text)
        compose.setContent {
            val snackbar = remember { SnackbarHostState() }
            WiredTheme(theme) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    ComposeScreen(state = state, now = now, actions = actions, snackbar = snackbar)
                }
            }
        }
        compose.onNodeWithText("> edit post").assertIsDisplayed()
        compose.onNodeWithContentDescription("poll").assertIsNotEnabled()
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/ComposeScreen_edit_${next.name}.png")
        }
    }

    @Test
    fun `says edit while the edited post loads or after it failed`() {
        show(ComposeUiState(isLoadingEdit = true))
        compose.onNodeWithText("> edit post").assertIsDisplayed()
        shown.value = ComposeUiState(text = "x", isEditFailed = true)
        compose.waitForIdle()
        compose.onNodeWithText("> edit post").assertIsDisplayed()
        compose.onNodeWithContentDescription("send").assertIsNotEnabled()
    }

    @Test
    fun `shows that the post is being sent`() {
        show(ComposeUiState(text = "Hello world", isSending = true))
        compose.onNodeWithContentDescription("sending…").assertIsNotEnabled()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows a failure on the snackbar`() {
        show(message = "that did not work")
        compose.onNodeWithText("that did not work").assertIsDisplayed()
    }

    @Test
    fun `writes typed text and warnings into the fields`() {
        show(ComposeUiState(isSpoilerShown = true))
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("food")
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("Hello")
        assertEquals(
            "food",
            actions.fields.spoiler.text
                .toString(),
        )
        assertEquals(
            "Hello",
            actions.fields.text.text
                .toString(),
        )
    }

    @Test
    fun `keeps every character of fast typing`() {
        show()
        val typed = "droidprobe fast typing test 1234567890"
        compose.onAllNodes(hasSetTextAction())[0].performTextInput(typed)
        compose.onNodeWithText(typed).assertIsDisplayed()
        assertEquals(
            typed,
            actions.fields.text.text
                .toString(),
        )
    }

    @Test
    fun `inserts a picked emoji into the empty text`() {
        show()
        compose.onNodeWithContentDescription("emoji").performClick()
        compose.onNodeWithText("> pick an emoji").assertIsDisplayed()
        compose.onNodeWithText("👍").performClick()
        compose.onNodeWithText("> pick an emoji").assertDoesNotExist()
        assertEquals(
            "👍 ",
            actions.fields.text.text
                .toString(),
        )
    }

    @Test
    fun `completes a shortcode from the suggestions`() {
        show()
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("hi :wir")
        compose.onNodeWithText(":wiredcat:").assertIsDisplayed()
        compose.onNodeWithText(":wiredcat:").performClick()
        compose.waitForIdle()
        assertEquals(
            "hi :wiredcat: ",
            actions.fields.text.text
                .toString(),
        )
        compose.onNodeWithText(":wiredcat:").assertDoesNotExist()
    }

    @Test
    fun `closes the emoji picker without inserting when it is dismissed`() {
        show()
        compose.onNodeWithContentDescription("emoji").performClick()
        compose.onNodeWithContentDescription("Close sheet").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("> pick an emoji").assertDoesNotExist()
        assertEquals(
            "",
            actions.fields.text.text
                .toString(),
        )
    }

    @Test
    fun `passes the buttons on`() {
        show(ComposeUiState(text = "Hello"))
        compose.onNodeWithContentDescription("cw").performClick()
        compose.onNodeWithContentDescription("send").performClick()
        compose.onNodeWithContentDescription("close").performClick()
        assertEquals(listOf(1, 1, 1), listOf(toggles, sends, closes))
    }

    @Test
    fun `offers the markdown switch only where the server formats markdown`() {
        show(ComposeUiState())
        compose.onNodeWithContentDescription("markdown").assertDoesNotExist()
    }

    @Test
    fun `the markdown switch shows its state and switches`() {
        show(ComposeUiState(isMarkdownAvailable = true))
        compose.onNodeWithContentDescription("markdown").assertIsSelected()
        compose.onNodeWithContentDescription("emoji").assertWidthIsAtLeast(48.dp)
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("markdown").performClick()
        assertEquals(1, markdownToggles)
        shown.value = ComposeUiState(isMarkdownAvailable = true, isMarkdown = false)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("markdown").assertIsNotSelected()
    }

    @Test
    fun `picks a visibility from the menu`() {
        show(ComposeUiState(availableVisibilities = Visibility.entries))
        compose.onNodeWithContentDescription("public").performClick()
        listOf("public", "unlisted", "followers", "direct", "local").forEach { name ->
            compose.onNodeWithText(name).assertIsDisplayed()
        }
        compose.onNodeWithText("followers").performClick()
        assertEquals(listOf(Visibility.FollowersOnly), picked)
        compose.onNodeWithText("unlisted").assertDoesNotExist()
    }

    @Test
    fun `offers only the visibilities of the state and names the chosen one`() {
        show(ComposeUiState(visibility = Visibility.Direct))
        compose.onNodeWithContentDescription("direct").performClick()
        compose.onNodeWithText("unlisted").assertIsDisplayed()
        compose.onNodeWithText("local").assertDoesNotExist()
    }

    @Test
    fun `names the visibility beside its glyph`() {
        show(ComposeUiState(visibility = Visibility.FollowersOnly))
        compose.onAllNodesWithContentDescription("followers").assertCountEquals(1)
        // The name has no semantics of its own, so it shows as the room it takes before the next button.
        compose.onNodeWithText("followers").assertDoesNotExist()
        val button = compose.onNodeWithContentDescription("followers").getUnclippedBoundsInRoot()
        val next = compose.onNodeWithContentDescription("media").getUnclippedBoundsInRoot()
        assertTrue(next.left - button.right > 24.dp)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `reads the counter as a sentence`() {
        show(ComposeUiState(text = "x".repeat(485)))
        compose
            .onNodeWithContentDescription("15 characters left")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        shown.value = ComposeUiState(text = "x".repeat(504))
        compose.onNodeWithContentDescription("4 characters too many").assertIsDisplayed()
        shown.value = ComposeUiState(text = "x")
        compose
            .onNodeWithContentDescription("499 characters left")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
    }

    @Test
    fun `says why the post cannot be sent`() {
        show(ComposeUiState())
        val reasons =
            listOf(
                "too long to send",
                "waiting for the post being answered or quoted",
                "a file failed: retry or remove it",
                "waiting for files to upload",
                "fill in every poll option",
            )
        reasons.forEach { compose.onNodeWithText(it).assertDoesNotExist() }
        val uploading =
            AttachmentState(
                localId = "media-1",
                uri = "content://media/1",
                mimeType = "image/png",
                description = "",
                status = AttachmentStatus.Uploading,
            )
        shown.value = ComposeUiState(text = "look", attachments = listOf(uploading))
        compose.onNodeWithText("waiting for files to upload").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        shown.value = shown.value.copy(isSending = true)
        compose.onNodeWithText("waiting for files to upload").assertDoesNotExist()
    }

    @Test
    fun `hides the poll button where the server has no polls`() {
        show(ComposeUiState(isPollAvailable = false))
        compose.onNodeWithContentDescription("media").assertIsDisplayed()
        compose.onNodeWithContentDescription("poll").assertDoesNotExist()
    }

    @Test
    fun `names every visibility on its button`() {
        show()
        val names =
            mapOf(
                Visibility.Public to "public",
                Visibility.Unlisted to "unlisted",
                Visibility.FollowersOnly to "followers",
                Visibility.Direct to "direct",
                Visibility.LocalOnly to "local",
            )
        names.forEach { (visibility, name) ->
            shown.value = ComposeUiState(visibility = visibility)
            compose.waitForIdle()
            compose.onNodeWithContentDescription(name).assertIsDisplayed()
        }
    }
}
