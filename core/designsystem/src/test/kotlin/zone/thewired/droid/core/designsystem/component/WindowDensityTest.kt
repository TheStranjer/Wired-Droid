package zone.thewired.droid.core.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** How much the caller's text size differs from the one a new window starts with. */
private const val SCALE = 1.7f

/** How far two font scales may differ and still be the same. */
private const val TOLERANCE = 0.001f

/** Draws [content] with its text [SCALE] times the surrounding size. */
@Composable
internal fun Scaled(content: @Composable () -> Unit) {
    val outer = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density = outer.density, fontScale = outer.fontScale * SCALE),
        content = content,
    )
}

@RunWith(AndroidJUnit4::class)
class WindowDensityTest {
    @get:Rule
    val compose = WiredComposeRule()

    /** The font scale each slot saw, by the slot's name. */
    private val seen = mutableMapOf<String, Float>()

    /** The font scale around the caller's scaled density. */
    private var outerFontScale = 0f

    /** Shows [content] in the theme, with its text [SCALE] times the surrounding size. */
    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            outerFontScale = LocalDensity.current.fontScale
            WiredTheme { Scaled(content) }
        }
        compose.waitForIdle()
    }

    /** Records the font scale here under [name] and shows [name]. */
    @Composable
    private fun Slot(name: String) {
        seen[name] = LocalDensity.current.fontScale
        Text(name)
    }

    /** Asserts that the slot called [name] saw the caller's font scale. */
    private fun assertCallerScale(name: String) {
        assertEquals(
            expected = outerFontScale * SCALE,
            actual = seen.getValue(name),
            absoluteTolerance = TOLERANCE,
            message = name,
        )
    }

    @Test
    fun `an alert dialog gives every slot the caller's text size`() {
        show {
            WiredAlertDialog(
                onDismissRequest = {},
                confirmButton = { Slot("ok") },
                dismissButton = { Slot("cancel") },
                title = { Slot("title") },
                text = { Slot("body") },
            )
        }

        listOf("ok", "cancel", "title", "body").forEach(::assertCallerScale)
    }

    @Test
    fun `an alert dialog leaves out the slots it is not given`() {
        show { WiredAlertDialog(onDismissRequest = {}, confirmButton = { Text("ok") }) }

        compose.onNodeWithText("ok").assertIsDisplayed()
    }

    @Test
    fun `a dropdown menu gives its items the caller's text size`() {
        show { WiredDropdownMenu(isExpanded = true, onDismissRequest = {}) { Slot("item") } }

        assertCallerScale("item")
        compose.onNodeWithText("item").assertIsDisplayed()
    }

    @Test
    fun `a closed dropdown menu draws nothing`() {
        show { WiredDropdownMenu(isExpanded = false, onDismissRequest = {}) { Slot("item") } }

        compose.onNodeWithText("item").assertDoesNotExist()
        assertFalse("item" in seen)
    }

    @Test
    fun `a bottom sheet gives its content the caller's text size`() {
        show { WiredModalBottomSheet(onDismissRequest = {}) { Slot("sheet") } }

        assertCallerScale("sheet")
        compose.onNodeWithText("sheet").assertIsDisplayed()
    }
}
