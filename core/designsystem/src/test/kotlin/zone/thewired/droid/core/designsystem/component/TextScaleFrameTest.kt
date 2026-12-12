package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class TextScaleFrameTest {
    @get:Rule
    val compose = WiredComposeRule()

    /** Every value a pinch ended on. */
    private val ended = mutableListOf<Float>()

    @Test
    fun `multiplies the font scale and keeps the density`() {
        var outer: Density? = null
        var inner: Density? = null
        compose.setContent {
            outer = LocalDensity.current
            TextScaleFrame(scale = 1.5f) { inner = LocalDensity.current }
        }
        compose.waitForIdle()
        val around = checkNotNull(outer)
        val within = checkNotNull(inner)
        assertEquals(around.fontScale * 1.5f, within.fontScale)
        assertEquals(around.density, within.density)
    }

    @Test
    fun `a pinch outwards grows the text and reports where it ended`() {
        setFrame(snap = { it })

        pinchOutwards()

        assertTrue(ended.single() > 1f)
    }

    @Test
    fun `without a snap the pinch is off`() {
        setFrame(snap = null)

        pinchOutwards()

        assertEquals(emptyList(), ended)
    }

    @Test
    fun `shows the readout while the fingers are down`() {
        setFrame(snap = { 2f })

        compose.onNodeWithTag("frame").performTouchInput {
            down(0, center - Offset(10f, 0f))
            down(1, center + Offset(10f, 0f))
            moveTo(0, center - Offset(300f, 0f))
            moveTo(1, center + Offset(300f, 0f))
        }
        compose.onNodeWithText("text 200%").assertIsDisplayed()

        compose.onNodeWithTag("frame").performTouchInput {
            up(0)
            up(1)
        }
        compose.onNodeWithText("text 200%").assertDoesNotExist()
        assertEquals(listOf(2f), ended)
    }

    @Test
    fun `one finger still scrolls what is inside`() {
        var scroll: ScrollState? = null
        setFrame(snap = { it }) {
            val state = rememberScrollState()
            scroll = state
            Column(Modifier.fillMaxSize().verticalScroll(state)) {
                repeat(50) { Text("row $it") }
            }
        }

        compose.onNodeWithTag("frame").performTouchInput { swipeUp() }
        compose.waitForIdle()

        assertTrue(checkNotNull(scroll).value > 0)
        assertEquals(emptyList(), ended)
    }

    /** Shows a full-screen frame tagged `frame` around [content], pinching through [snap]. */
    private fun setFrame(
        snap: ((Float) -> Float)?,
        content: @Composable () -> Unit = {},
    ) {
        compose.setContent {
            TextScaleFrame(
                scale = 1f,
                modifier = Modifier.fillMaxSize().testTag("frame"),
                snapScale = snap,
                onPinchEnd = { ended += it },
                content = content,
            )
        }
    }

    /** Spreads two fingers apart from the middle of the frame and lifts them. */
    private fun pinchOutwards() {
        compose.onNodeWithTag("frame").performTouchInput {
            pinch(
                start0 = center - Offset(10f, 0f),
                end0 = center - Offset(300f, 0f),
                start1 = center + Offset(10f, 0f),
                end1 = center + Offset(300f, 0f),
            )
        }
        compose.waitForIdle()
    }
}
