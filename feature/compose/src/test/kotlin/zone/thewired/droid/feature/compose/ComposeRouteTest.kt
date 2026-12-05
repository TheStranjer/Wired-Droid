package zone.thewired.droid.feature.compose

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.app.ActivityOptionsCompat
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PollDraft
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.PostSource
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.ScheduledPost
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import zone.thewired.droid.feature.compose.ComposeTestDoubles.target
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ComposeRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val drafts = mutableListOf<PostDraft>()
    private val went = mutableListOf<String>()
    private val store = ComposeTestDoubles.FakeDraftStore()

    /** Where system back is pressed, once the screen is shown. */
    private var backOwner: OnBackPressedDispatcherOwner? = null

    /** The names of the picker contracts launched so far. */
    private val launches = mutableListOf<String>()

    private fun show(
        replyToId: String? = null,
        limits: ServerLimits = ServerLimits.DEFAULT,
        pickedUris: List<String>? = null,
        onOpenDrafts: (() -> Unit)? = null,
        editId: String? = null,
    ) {
        val start = ComposeStart(replyToId = replyToId, editId = editId)
        session.publishing.publish = { draft ->
            drafts += draft.copy(idempotencyKey = null)
            Outcome.Success(SampleData.post("99"))
        }
        session.publishing.upload = { Outcome.Success(ComposeTestDoubles.attachment("id-${it.fileName}")) }
        val viewModel =
            ComposeViewModel(
                account = key.storageKey,
                start = start,
                dependencies =
                    ComposeTestDoubles.dependencies(
                        sessions = SessionProvider { session },
                        accounts =
                            ComposeTestDoubles.FakeAccountRepository(
                                listOf(account(features = setOf(Capability.Polls), limits = limits)),
                            ),
                        log = compose.log,
                        drafts = store,
                    ),
                savedState = SavedStateHandle(),
            )
        val owner = pickerOwner(pickedUris.orEmpty())
        compose.setContent {
            backOwner = LocalOnBackPressedDispatcherOwner.current
            WiredTheme {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                    ComposeRoute(
                        account = key.storageKey,
                        start = start,
                        onFinish = { post, confirmation ->
                            went += post?.let { "sent ${it.id}: $confirmation" } ?: confirmation
                        },
                        onClose = { went += "close" },
                        onOpenDrafts = onOpenDrafts,
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                    )
                }
            }
        }
    }

    /** An owner whose registry answers every launch of a picker with the files at [uris], or with a cancel. */
    private fun pickerOwner(uris: List<String>): ActivityResultRegistryOwner =
        object : ActivityResultRegistryOwner {
            override val activityResultRegistry: ActivityResultRegistry =
                object : ActivityResultRegistry() {
                    override fun <I : Any?, O : Any?> onLaunch(
                        requestCode: Int,
                        contract: ActivityResultContract<I, O>,
                        input: I,
                        options: ActivityOptionsCompat?,
                    ) {
                        launches += contract.javaClass.simpleName
                        if (uris.isEmpty()) {
                            dispatchResult(requestCode, Activity.RESULT_CANCELED, null)
                        } else {
                            val clip = ClipData.newRawUri(null, uris.first().toUri())
                            uris.drop(1).forEach { clip.addItem(ClipData.Item(it.toUri())) }
                            dispatchResult(requestCode, Activity.RESULT_OK, Intent().apply { clipData = clip })
                        }
                    }
                }
        }

    @Test
    fun `sends what was typed and reports it`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("Hello world")
        compose.onNodeWithContentDescription("send").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("sent 99: posted"), went)
        assertEquals(listOf(PostDraft(text = "Hello world", visibility = Visibility.Public)), drafts)
    }

    @Test
    fun `a saved edit closes the composer`() {
        val thread = PostThread(ancestors = emptyList(), focus = target(), descendants = emptyList())
        session.timelines.thread = { Outcome.Success(thread) }
        session.publishing.source = { Outcome.Success(PostSource(text = "typed before", spoilerText = "")) }
        session.publishing.edit = { _, _ -> Outcome.Success(target()) }
        show(editId = "7", onOpenDrafts = { went += "drafts" })
        compose.waitUntilAtLeastOneExists(hasText("typed before"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("drafts").assertDoesNotExist()
        compose.onNodeWithContentDescription("send").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("close"), went)
    }

    @Test
    fun `says when the post was scheduled`() {
        show()
        session.publishing.schedule = { _, at -> Outcome.Success(ScheduledPost(id = "s1", at = at)) }
        compose.onNode(hasSetTextAction()).performTextInput("hi")
        compose.onNodeWithContentDescription("schedule").performClick()
        compose.onNodeWithContentDescription("next").performClick()
        compose.onNodeWithContentDescription("set").performClick()
        compose.onNodeWithContentDescription("send later").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertTrue(went.single().startsWith("scheduled for "))
        assertEquals(emptyList(), drafts)
    }

    @Test
    fun `says so when the post could not be sent`() {
        show()
        session.publishing.publish = { Outcome.Failure(SessionError.NotFound) }
        compose.onNode(hasSetTextAction()).performTextInput("Hello world")
        compose.onNodeWithContentDescription("send").performClick()
        compose.waitUntilAtLeastOneExists(hasText("couldn’t send: not found"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Hello world").assertIsDisplayed()
        assertEquals(emptyList(), went)
    }

    @Test
    fun `closes without sending`() {
        show()
        compose.onNodeWithContentDescription("close").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("close"), went)
        assertEquals(emptyList(), drafts)
    }

    @Test
    fun `closing keeps the draft`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("hi")
        compose.onNodeWithContentDescription("close").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("hi"), keptTexts())
    }

    @Test
    fun `opening drafts keeps the draft first`() {
        show(onOpenDrafts = { went += "drafts" })
        compose.onNode(hasSetTextAction()).performTextInput("hi")
        compose.onNodeWithContentDescription("drafts").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("drafts"), went)
        assertEquals(listOf("hi"), keptTexts())
    }

    @Test
    fun `system back keeps the draft and closes`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("hi")
        compose.waitForIdle()
        compose.runOnUiThread { checkNotNull(backOwner).onBackPressedDispatcher.onBackPressed() }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("close"), went)
        assertEquals(listOf("hi"), keptTexts())
    }

    /** The texts of the drafts the route's view model has kept. */
    private fun keptTexts(): List<String> =
        store.kept.value[key.storageKey]
            .orEmpty()
            .map { it.text }

    @Test
    fun `discarding an unchecked reply closes without sending`() {
        session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
        show(replyToId = "7")
        compose.waitUntilAtLeastOneExists(hasContentDescription("continue"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("continue").performClick()
        compose.waitUntilAtLeastOneExists(hasText("> who sees this reply?"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("discard draft").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("close"), went)
        assertEquals(emptyList(), drafts)
    }

    @Test
    fun `shows the post being answered with the handles to answer`() {
        val thread = PostThread(ancestors = emptyList(), focus = target(), descendants = emptyList())
        session.timelines.thread = { Outcome.Success(thread) }
        show(replyToId = "7")
        compose.waitUntilAtLeastOneExists(hasText("Hello target"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> reply").assertIsDisplayed()
        compose.onNode(hasSetTextAction() and hasText("@lain@wired.example", substring = true)).assertIsDisplayed()
    }

    @Test
    fun `attaches the files the picker returns and sends them`() {
        show(pickedUris = listOf("content://m/a.png", "content://m/b.png"))
        compose.onNodeWithContentDescription("media").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            compose.onAllNodes(hasText("description sent")).fetchSemanticsNodes().size == 2
        }
        assertEquals(listOf("PickMultipleVisualMedia"), launches)
        compose.onNodeWithContentDescription("send").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(
            listOf(PostDraft(text = "", visibility = Visibility.Public, mediaIds = listOf("id-a.png", "id-b.png"))),
            drafts,
        )
    }

    @Test
    fun `asks for a single file when one slot is left`() {
        show(limits = ServerLimits.DEFAULT.copy(maxMediaAttachments = 1), pickedUris = listOf("content://m/a.png"))
        compose.onNodeWithContentDescription("media").performClick()
        compose.waitUntilAtLeastOneExists(hasText("description sent"), timeoutMillis = WAIT_MILLIS)
        assertEquals(listOf("PickVisualMedia"), launches)
    }

    @Test
    fun `attaches nothing when the picker is cancelled`() {
        show()
        compose.onNodeWithContentDescription("media").performClick()
        compose.waitForIdle()
        assertEquals(listOf("PickMultipleVisualMedia"), launches)
        compose.onNodeWithContentDescription("sensitive").assertDoesNotExist()
    }

    @Test
    fun `sends a poll written on the screen`() {
        show()
        compose.onNodeWithContentDescription("poll").performClick()
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("Hello")
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("yes")
        compose.onAllNodes(hasSetTextAction())[2].performTextInput("no")
        compose.onNodeWithContentDescription("send").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        val poll = PollDraft(options = listOf("yes", "no"), expiresInSeconds = 86_400, isMultipleChoice = false)
        assertEquals(listOf(PostDraft(text = "Hello", visibility = Visibility.Public, poll = poll)), drafts)
    }
}

/** How long a test lets the view model do its work on its own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L
