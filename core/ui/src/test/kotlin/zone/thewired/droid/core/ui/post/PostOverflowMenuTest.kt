package zone.thewired.droid.core.ui.post

import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.ConnectedReason
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.core.ui.account.LocalActiveAccountId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class PostOverflowMenuTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val post = SampleData.post("1")
    private val blockQuestion = "> block ${post.author.handle}?"
    private val recorded = mutableListOf<PostAction>()
    private val started = mutableListOf<Intent>()
    private val opened = mutableListOf<String>()
    private val entries = listOf("copy link", "share", "open in browser")
    private val editing = Capabilities(setOf(Capability.Editing))
    private var theme by mutableStateOf(ThemeName.Wired)
    private var clipboard: ClipboardManager? = null

    private val uriHandler =
        object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }

    private fun show(
        shown: Post = post,
        capabilities: Capabilities = Capabilities.NONE,
        activeId: String? = null,
    ) {
        compose.setContent {
            val base = LocalContext.current
            clipboard = base.getSystemService(ClipboardManager::class.java)
            CompositionLocalProvider(
                LocalContext provides RecordingContext(base, started),
                LocalUriHandler provides uriHandler,
                LocalAccountCapabilities provides capabilities,
                LocalActiveAccountId provides activeId,
            ) {
                WiredTheme(theme) {
                    Box(Modifier.background(WiredTheme.colors.background)) {
                        PostCard(post = shown, now = PostFixtures.now, onAction = { recorded += it })
                    }
                }
            }
        }
    }

    private fun choose(entry: String) {
        compose.onNodeWithContentDescription("more").performClick()
        compose.onNodeWithText(entry).performClick()
        compose.waitForIdle()
    }

    @Test
    fun `the more button opens the menu`() {
        show()

        compose.onNodeWithContentDescription("more").performClick()

        entries.forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `copy link puts the address on the clipboard`() {
        show()

        choose("copy link")

        val copied = clipboard?.primaryClip?.getItemAt(0)?.text
        assertEquals(post.url, copied?.toString())
        compose.onNodeWithText("copy link").assertDoesNotExist()
    }

    @Test
    fun `share offers the address to other apps`() {
        show()

        choose("share")

        val chooser = started.single()
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = assertNotNull(chooser.offeredIntent())
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        assertEquals(post.url, send.getStringExtra(Intent.EXTRA_TEXT))
        compose.onNodeWithText("share").assertDoesNotExist()
    }

    @Test
    fun `open in browser opens the address`() {
        show()

        choose("open in browser")

        assertEquals(listOf(assertNotNull(post.url)), opened)
        compose.onNodeWithText("open in browser").assertDoesNotExist()
    }

    @Test
    fun `another account's post without an address offers only mute, block and report`() {
        show(post.copy(url = null), activeId = "someone else")

        compose.onNodeWithContentDescription("more").performClick()

        compose.onNodeWithText("mute author").assertIsDisplayed()
        compose.onNodeWithText("block author").assertIsDisplayed()
        compose.onNodeWithText("report").assertIsDisplayed()
        entries.forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun `nothing reaches the card's action handler`() {
        show()

        entries.forEach { entry ->
            choose(entry)
            assertEquals(emptyList<PostAction>(), recorded, entry)
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h900dp")
    fun `the more button stays on the row, at a smaller size, on a narrow screen`() {
        show(capabilities = Capabilities(setOf(Capability.QuotePosting, Capability.EmojiReactions)))

        compose
            .onNodeWithContentDescription("more")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(32.dp)
            .assertHeightIsAtLeast(32.dp)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/PostOverflowMenu_narrow.png")
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `the open menu`() {
        show(activeId = "someone else")
        compose.onNodeWithContentDescription("more").performClick()

        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onNodeWithText("copy link").assertIsDisplayed()
            compose.onNodeWithText("block author").assertIsDisplayed()
            compose.onNodeWithText("report").assertIsDisplayed()
            captureScreenRoboImage("build/outputs/roborazzi/PostOverflowMenu_${next.name}.png")
        }
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `the open menu of an own post`() {
        show(post.copy(poll = null), capabilities = editing, activeId = post.author.id)
        compose.onNodeWithContentDescription("more").performClick()

        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onNodeWithText("edit").assertIsDisplayed()
            compose.onNodeWithText("pin to profile").assertIsDisplayed()
            compose.onNodeWithText("delete").assertIsDisplayed()
            captureScreenRoboImage("build/outputs/roborazzi/PostOverflowMenu_own_${next.name}.png")
        }
    }

    @Test
    fun `pin takes one tap`() {
        show(activeId = post.author.id)

        choose("pin to profile")

        assertEquals(listOf<PostAction>(PostMenuAction.TogglePin), recorded)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `unpin takes one tap`() {
        show(post.copy(isPinned = true), activeId = post.author.id)

        choose("unpin from profile")

        assertEquals(listOf<PostAction>(PostMenuAction.TogglePin), recorded)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `show less takes one tap`() {
        show(shown = post.copy(connectedReasons = listOf(ConnectedReason.Followed)), activeId = "someone else")

        choose("show less like this")

        assertEquals(listOf<PostAction>(PostMenuAction.ShowLess), recorded)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `edit opens the composer`() {
        show(post.copy(poll = null), capabilities = editing, activeId = post.author.id)

        choose("edit")

        assertEquals(listOf<PostAction>(PostAction.Edit), recorded)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `no edit on a server that can't`() {
        show(post.copy(poll = null), activeId = post.author.id)

        compose.onNodeWithContentDescription("more").performClick()

        compose.onNodeWithText("delete").assertIsDisplayed()
        compose.onNodeWithText("edit").assertDoesNotExist()
    }

    /** Shows the reader's own post and chooses delete in its menu. */
    private fun askToDelete() {
        show(activeId = post.author.id)
        choose("delete")
    }

    @Test
    @Config(qualifiers = "w320dp-h900dp")
    fun `delete asks first`() {
        askToDelete()

        compose.onNodeWithText("> delete this post?").assertIsDisplayed()
        assertEquals(emptyList<PostAction>(), recorded)
    }

    @Test
    @Config(qualifiers = "w320dp-h900dp")
    fun `confirming deletes`() {
        askToDelete()

        compose.onNodeWithText("[delete]").performClick()

        assertEquals(listOf<PostAction>(PostMenuAction.Delete), recorded)
        compose.onNodeWithText("> delete this post?").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w320dp-h900dp")
    fun `cancelling keeps the post`() {
        askToDelete()

        compose.onNodeWithText("[never mind]").performClick()

        compose.onNodeWithText("> delete this post?").assertDoesNotExist()
        assertEquals(emptyList<PostAction>(), recorded)
    }

    @Test
    fun `others' posts have no delete`() {
        show(activeId = "someone else")

        compose.onNodeWithContentDescription("more").performClick()

        compose.onNodeWithText("copy link").assertIsDisplayed()
        compose.onNodeWithText("delete").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w320dp-h900dp")
    fun `the delete question`() {
        askToDelete()

        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onNodeWithText("> delete this post?").assertIsDisplayed()
            compose.onNode(isDialog()).captureRoboImage("build/outputs/roborazzi/PostDeleteDialog_${next.name}.png")
        }
    }

    @Test
    fun `mute author takes one tap`() {
        show(activeId = "someone else")

        choose("mute author")

        assertEquals(listOf<PostAction>(PostMenuAction.MuteAuthor), recorded)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    /** Shows another account's post and chooses block in its menu. */
    private fun askToBlock() {
        show(activeId = "someone else")
        choose("block author")
    }

    @Test
    @Config(qualifiers = "w320dp-h900dp")
    fun `block author asks first`() {
        askToBlock()

        compose.onNodeWithText(blockQuestion).assertIsDisplayed()
        assertEquals(emptyList<PostAction>(), recorded)
    }

    @Test
    @Config(qualifiers = "w320dp-h900dp")
    fun `confirming blocks`() {
        askToBlock()

        compose.onNodeWithText("[block]").performClick()

        assertEquals(listOf<PostAction>(PostMenuAction.BlockAuthor), recorded)
        compose.onNodeWithText(blockQuestion).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w320dp-h900dp")
    fun `cancelling does not block`() {
        askToBlock()

        compose.onNodeWithText("[never mind]").performClick()

        compose.onNodeWithText(blockQuestion).assertDoesNotExist()
        assertEquals(emptyList<PostAction>(), recorded)
    }

    @Test
    @Config(qualifiers = "w320dp-h900dp")
    fun `the block question`() {
        askToBlock()

        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onNodeWithText(blockQuestion).assertIsDisplayed()
            compose.onNode(isDialog()).captureRoboImage("build/outputs/roborazzi/PostBlockDialog_${next.name}.png")
        }
    }

    @Test
    fun `report opens the dialog and sends the action`() {
        show(activeId = "someone else")
        choose("report")

        compose.onNodeWithText("[send]").performClick()

        assertEquals(listOf<PostAction>(PostMenuAction.Report(comment = "", isForwarded = false)), recorded)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    /** A context that records the activities it is asked to start instead of starting them. */
    private class RecordingContext(
        base: Context,
        private val intents: MutableList<Intent>,
    ) : ContextWrapper(base) {
        override fun startActivity(intent: Intent) {
            intents += intent
        }
    }
}

/** The intent a chooser offers, or null where the platform cannot say. */
internal fun Intent.offeredIntent(): Intent? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
    } else {
        null
    }
