package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.ComposeTestDoubles.composeViewModelFactory
import zone.thewired.droid.ComposeTestDoubles.draftsViewModelFactory
import zone.thewired.droid.TestDoubles.timelineViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.navigation.entries.composeEntry
import zone.thewired.droid.navigation.entries.draftsEntry
import zone.thewired.droid.navigation.entries.homeEntry
import kotlin.test.Test
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DraftsEntriesTest {
    @get:Rule
    val compose = WiredComposeRule()

    /** Shows [key], over [root] when given, through the composer's, the drafts' and the home entries. */
    private fun showEntry(
        key: NavKey,
        root: NavKey? = null,
        drafts: List<StoredDraft> = emptyList(),
    ) {
        val composeFactory = composeViewModelFactory()
        val draftsFactory = draftsViewModelFactory(drafts)
        val timelineFactory = timelineViewModelFactory()
        compose.setContent {
            val backStack = remember { mutableStateListOf(*listOfNotNull(root, key).toTypedArray()) }
            val navigator = remember { Navigator(backStack) }
            WiredTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = navigator::back,
                    entryProvider =
                        entryProvider<NavKey> {
                            homeEntry(navigator, timelineFactory)
                            composeEntry(
                                navigator = navigator,
                                factory = composeFactory,
                                onPublished = { _, _ -> },
                                onNotice = {},
                            )
                            draftsEntry(navigator, draftsFactory)
                        },
                )
            }
        }
    }

    /** A kept draft of a new post whose text is "kept text". */
    private fun keptDraft(): StoredDraft =
        StoredDraft(
            context = "new",
            text = "kept text",
            spoilerText = "",
            isSpoilerShown = false,
            visibility = Visibility.Public,
            isSensitive = false,
            isMarkdown = false,
            media = emptyList(),
            poll = null,
            addressed = emptyList(),
            idempotencyKey = "key",
            scheduledAt = null,
            language = null,
            savedAt = Instant.fromEpochSeconds(0),
        )

    @Test
    fun `drafts shows the kept drafts`() {
        showEntry(Drafts("a"), drafts = listOf(keptDraft()))
        compose.waitUntilAtLeastOneExists(hasText("kept text"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> drafts").assertIsDisplayed()
        compose.onNodeWithText("kept text").assertIsDisplayed()
    }

    @Test
    fun `the composer opens the drafts list`() {
        showEntry(Compose("a", null))
        compose.onNodeWithContentDescription("drafts").performClick()
        compose.waitUntilAtLeastOneExists(hasText("> drafts"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> drafts").assertIsDisplayed()
    }

    @Test
    fun `back from the drafts list returns to the composer`() {
        showEntry(Compose("a", null))
        compose.onNodeWithContentDescription("drafts").performClick()
        compose.waitUntilAtLeastOneExists(hasText("> drafts"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("> drafts").assertDoesNotExist()
        compose.onNodeWithText("> new post").assertIsDisplayed()
    }

    @Test
    fun `resuming a draft opens the composer`() {
        showEntry(Drafts("a"), root = Home("a"), drafts = listOf(keptDraft()))
        compose.waitUntilAtLeastOneExists(hasContentDescription("resume"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("resume").performClick()
        compose.waitUntilAtLeastOneExists(hasText("> new post"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> new post").assertIsDisplayed()
    }
}

/** How long a test lets a view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
