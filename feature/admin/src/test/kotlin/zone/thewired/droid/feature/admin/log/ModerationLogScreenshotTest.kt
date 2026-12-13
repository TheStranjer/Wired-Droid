package zone.thewired.droid.feature.admin.log

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onRoot
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminLogEntry
import zone.thewired.droid.core.testing.AdminSamples
import kotlin.test.Test

/** Draws the moderation log. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ModerationLogScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme being drawn. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** Actions that do nothing. */
    private val actions = ModerationLogActions(onBack = {}, onSearch = {})

    /** Shows the log of [shown], narrowed by [search], in the current theme. */
    private fun show(
        shown: List<AdminLogEntry>,
        search: String? = null,
    ) {
        val data = ModerationLogFixtures.loaded(shown)
        val searchField = TextFieldState(search.orEmpty())
        compose.setContent {
            val entries = data.collectAsLazyPagingItems()
            WiredTheme(theme) {
                ModerationLogScreen(
                    account = "@lain@wired.example",
                    search = search,
                    searchField = searchField,
                    entries = entries,
                    actions = actions,
                )
            }
        }
    }

    @Test
    fun `draws the log in every theme`() {
        show(listOf(AdminSamples.logEntry("1"), AdminSamples.logEntry("2").copy(actor = null)))
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/ModerationLog_${next.name}.png")
        }
    }

    @Test
    fun `draws the empty search result`() {
        show(emptyList(), search = "nobody")
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/ModerationLog_NoMatch.png")
    }
}
