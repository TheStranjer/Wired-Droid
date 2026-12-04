package zone.thewired.droid.feature.settings.filters

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.feature.settings.filters.FilterFixtures.now
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class FilterEditorScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val calls = mutableListOf<String>()
    private var state by mutableStateOf(FilterEditorUiState())
    private val keywords = mutableStateListOf(row("31", "finale"), row("32", "season 3", isWholeWord = false))

    private val actions =
        FilterEditorActions(
            onCancel = { calls += "cancel" },
            onAddKeyword = { calls += "add" },
            onRemoveKeyword = { calls += "remove $it" },
            onSetWholeWord = { index, isWholeWord -> calls += "whole $index $isWholeWord" },
            onSetContext = { context, isOn -> calls += "context $context $isOn" },
            onSetAction = { calls += "action $it" },
            onSetExpiry = { calls += "expiry $it" },
            onSave = { calls += "save" },
        )

    private fun row(
        id: String,
        text: String,
        isWholeWord: Boolean = true,
    ) = KeywordRow(id = id, text = TextFieldState(text), isWholeWord = isWholeWord)

    private fun show(
        initial: FilterEditorUiState = FilterEditorUiState(),
        isNew: Boolean = false,
    ) {
        state = initial
        val title = TextFieldState("spoilers")
        compose.setContent {
            WiredTheme {
                FilterEditorScreen(
                    state = state,
                    title = title,
                    keywords = keywords,
                    actions = actions,
                    isNew = isNew,
                )
            }
        }
    }

    private fun assertShown(text: String) {
        compose.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    private fun click(name: String) {
        compose.onNodeWithContentDescription(name).performScrollTo().performClick()
    }

    private fun assertNoButton(name: String) {
        compose.onNodeWithContentDescription(name).assertDoesNotExist()
    }

    @Test
    fun `shows the title, keywords, places, action and expiry`() {
        show()
        listOf("> edit filter", "spoilers", "> keywords", "finale", "season 3").forEach(::assertShown)
        val places = listOf("home and lists", "notifications", "public timelines", "threads", "profiles")
        (listOf("> filter in") + places + "> action" + "> expires").forEach(::assertShown)
        compose.onNodeWithText("home and lists").assertIsOn()
        compose.onNodeWithText("profiles").assertIsOff()
        compose.onNodeWithContentDescription("collapse").assertIsSelected()
        compose.onNodeWithContentDescription("never").assertIsSelected()
        val expiries = listOf("in 30 minutes", "in 1 hour", "in 6 hours", "in 1 day", "in 1 week")
        (expiries + "hide").forEach { compose.onNodeWithContentDescription(it).performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun `heads a new filter as new`() {
        show(isNew = true)
        assertShown("> new filter")
    }

    @Test
    fun `reports keyword, context, action and expiry changes`() {
        show()
        compose.onAllNodesWithText("whole word only")[0].performScrollTo().performClick()
        compose.onNodeWithText("profiles").performScrollTo().performClick()
        click("hide")
        click("in 1 day")
        click("add keyword")
        click("save")
        click("back")
        val expected =
            listOf("whole 0 false", "context ${FilterContext.Account} true", "action ${FilterAction.Hide}")
        assertEquals(expected + listOf("expiry ${FilterExpiry.Day}", "add", "save", "cancel"), calls)
    }

    @Test
    fun `removes a keyword only when there are several`() {
        show()
        compose.onAllNodesWithContentDescription("remove")[1].performScrollTo().performClick()
        assertEquals(listOf("remove 1"), calls)
        keywords.removeRange(1, 2)
        compose.waitForIdle()
        assertNoButton("remove")
    }

    @Test
    fun `hides the title, extra keywords, profiles and the action choice without filter groups`() {
        show(FilterEditorUiState(hasFilterGroups = false, action = FilterAction.Hide))
        assertShown("matching posts are hidden")
        compose.onNodeWithText("title").assertDoesNotExist()
        compose.onNodeWithText("profiles").assertDoesNotExist()
        assertNoButton("add keyword")
        assertNoButton("remove")
        assertNoButton("collapse")
    }

    @Test
    fun `offers keep current only for an expiring filter`() {
        show()
        assertNoButton("keep current")
        state = FilterEditorUiState(expiry = FilterExpiry.Kept, expiresAt = now)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("keep current").performScrollTo().assertIsSelected()
    }

    @Test
    fun `shows the problem`() {
        show()
        val texts =
            mapOf(
                FilterProblem.NoTitle to "give the filter a title",
                FilterProblem.NoKeyword to "add a word or phrase",
                FilterProblem.NoContext to "choose at least one place to filter",
            )
        texts.forEach { (problem, text) ->
            state = FilterEditorUiState(problem = problem)
            compose.waitForIdle()
            assertShown(text)
        }
    }

    @Test
    fun `disables save while saving`() {
        show(FilterEditorUiState(isSaving = true))
        compose.onNodeWithContentDescription("saving…").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun `shows only the header while loading`() {
        show(FilterEditorUiState(isLoading = true))
        assertShown("> edit filter")
        compose.onNodeWithText("> keywords").assertDoesNotExist()
        assertNoButton("save")
    }

    @Test
    fun `shows an error`() {
        show(FilterEditorUiState(error = SessionError.Forbidden))
        assertShown("not allowed")
        assertNoButton("dismiss")
    }
}
