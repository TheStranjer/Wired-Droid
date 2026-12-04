package zone.thewired.droid.feature.compose

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import kotlin.test.Test
import kotlin.test.assertEquals

/** The drafts list wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class DraftsRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey().storageKey
    private val store = ComposeTestDoubles.FakeDraftStore()
    private val resumed = mutableListOf<DraftTarget>()

    private fun show() {
        store.kept.value = mapOf(key to listOf(keptDraft("reply:7")))
        val viewModel =
            DraftsViewModel(
                account = key,
                drafts = store,
                accounts = ComposeTestDoubles.FakeAccountRepository(listOf(account())),
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                DraftsRoute(
                    account = key,
                    onResume = { resumed += it },
                    onBack = {},
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("kept words"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `resuming opens the composer on the draft's target`() {
        show()
        compose.onNodeWithContentDescription("resume").performClick()
        assertEquals(listOf(DraftTarget("7", null)), resumed)
    }

    @Test
    fun `deleting asks and then removes the draft`() {
        show()
        compose.onNodeWithContentDescription("delete").performClick()
        compose.onNode(hasContentDescription("delete") and hasAnyAncestor(isDialog())).performClick()
        compose.waitUntilDoesNotExist(hasText("kept words"), timeoutMillis = WAIT_MILLIS)
        assertEquals(listOf("delete reply:7"), store.calls)
    }
}

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
