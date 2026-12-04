package zone.thewired.droid.feature.settings.filters

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.feature.settings.filters.FilterFixtures.now
import zone.thewired.droid.feature.settings.filters.FilterFixtures.politics
import zone.thewired.droid.feature.settings.filters.FilterFixtures.spoilers
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class FiltersScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var theme by mutableStateOf(ThemeName.Wired)

    private fun showList(state: FiltersUiState) {
        val actions =
            FiltersActions(
                onBack = {},
                onAdd = {},
                onEdit = {},
                onDelete = {},
                onRetry = {},
                onDismissError = {},
            )
        compose.setContent {
            WiredTheme(theme) {
                FiltersScreen(state = state, actions = actions, now = now, account = "@lain@wired.example")
            }
        }
    }

    private fun captureEditor(
        state: FilterEditorUiState,
        title: String,
        keyword: String,
        isNew: Boolean,
    ) {
        val actions =
            FilterEditorActions(
                onCancel = {},
                onAddKeyword = {},
                onRemoveKeyword = {},
                onSetWholeWord = { _, _ -> },
                onSetContext = { _, _ -> },
                onSetAction = {},
                onSetExpiry = {},
                onSave = {},
            )
        val keywords = mutableStateListOf(KeywordRow(text = TextFieldState(keyword)))
        val typedTitle = TextFieldState(title)
        compose.setContent {
            WiredTheme {
                FilterEditorScreen(
                    state = state,
                    title = typedTitle,
                    keywords = keywords,
                    actions = actions,
                    isNew = isNew,
                )
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws the filters in every theme`() {
        showList(FiltersUiState(isLoading = false, filters = listOf(spoilers, politics)))
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/FiltersScreen_${next.name}.png")
        }
    }

    @Test
    fun `draws the empty filter list`() {
        showList(FiltersUiState(isLoading = false))
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws the editor of a new filter`() =
        captureEditor(state = FilterEditorUiState(), title = "", keyword = "", isNew = true)

    @Test
    fun `draws the editor without filter groups`() {
        val state =
            FilterEditorUiState(
                contexts = setOf(FilterContext.Home, FilterContext.Public),
                action = FilterAction.Hide,
                expiry = FilterExpiry.Kept,
                expiresAt = now,
                hasFilterGroups = false,
            )
        captureEditor(state = state, title = "finale", keyword = "finale", isNew = false)
    }
}
