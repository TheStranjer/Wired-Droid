package zone.thewired.droid.feature.settings.connected

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ConnectedWeightsScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val calls = mutableListOf<String>()
    private val previews = mutableListOf<Pair<ConnectedWeight, Double>>()

    private val actions =
        ConnectedWeightsActions(
            onBack = { calls += "back" },
            onPreview = { weight, value -> previews += weight to value },
            onSave = { calls += "save" },
            onReset = { calls += "reset" },
            onRetry = { calls += "retry" },
            onDismissError = { calls += "dismiss" },
        )

    private fun show(state: ConnectedWeightsUiState = ConnectedWeightsUiState()) {
        compose.setContent {
            WiredTheme {
                ConnectedWeightsScreen(state = state, actions = actions)
            }
        }
    }

    private fun showWeights() = show(ConnectedWeightsUiState(isLoading = false, weights = ConnectedWeights()))

    private fun click(name: String) {
        compose.onNodeWithContentDescription(name).performClick()
    }

    @Test
    fun `shows each weight with its value`() {
        showWeights()
        val labels = listOf("people you interact with", "posts from accounts you don’t follow", "20%", "×0.7")
        labels.forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        compose.onAllNodesWithText("×1.0")[0].performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `moving a slider previews and letting go saves`() {
        showWeights()
        compose
            .onNodeWithContentDescription("what is taking off right now")
            .performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(2f)) }
        compose.waitForIdle()
        assertContains(previews, ConnectedWeight.Velocity to 2.0)
        assertEquals(listOf("save"), calls)
    }

    @Test
    fun `reset asks for the defaults`() {
        showWeights()
        compose.onNodeWithContentDescription("reset to defaults").performScrollTo().performClick()
        assertEquals(listOf("reset"), calls)
    }

    @Test
    fun `says it is loading`() {
        show()
        compose.onNodeWithText("loading…").assertIsDisplayed()
    }

    @Test
    fun `says the server has no connected timeline`() {
        show(ConnectedWeightsUiState(isLoading = false, isSupported = false))
        compose.onNodeWithText("this server has no connected timeline").assertIsDisplayed()
        compose.onNodeWithContentDescription("what is taking off right now").assertDoesNotExist()
    }

    @Test
    fun `a failure offers a retry`() {
        show(ConnectedWeightsUiState(isLoading = false, error = SessionError.Network("offline")))
        click("retry")
        click("dismiss")
        assertEquals(listOf("retry", "dismiss"), calls)
    }
}
