package zone.thewired.droid.feature.settings.connected

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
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
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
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
            onSetConsent = { calls += "consent $it" },
            onSetLanguageFilter = { calls += "filter $it" },
            onSetModelShared = { calls += "share $it" },
            onSetLanguages = { calls += "languages $it" },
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
    fun `shows a slider for content and visual likeness`() {
        showWeights()
        val labels = listOf("posts whose words are like what you like", "posts whose pictures are like what you like")
        labels.forEach { label ->
            compose.onNodeWithText(label).performScrollTo().assertIsDisplayed()
            compose.onNodeWithContentDescription(label).performScrollTo().assertIsDisplayed()
        }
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

    /** Shows the loaded screen of a reader who chose [consent], with the filter keeping two languages. */
    private fun showPreferences(consent: ConnectedConsent? = ConnectedConsent.Learning) =
        show(
            ConnectedWeightsUiState(
                isLoading = false,
                weights = ConnectedWeights(),
                preferences = ConnectedPreferences(consent, true, listOf("en", "ja")),
            ),
        )

    @Test
    fun `shows the consent choices with the reader's chosen`() {
        showPreferences()
        compose.onNodeWithText("> how much connected may learn").assertIsDisplayed()
        compose.onNodeWithText("off").assertIsNotSelected()
        compose.onNodeWithText("ranked for me").assertIsNotSelected()
        compose.onNodeWithText("learning").assertIsSelected()
        compose.onNodeWithText("on this phone").assertIsNotSelected()
    }

    @Test
    fun `tapping a consent asks for it`() {
        showPreferences()
        compose.onNodeWithText("ranked for me").performClick()
        assertEquals(listOf("consent Connected"), calls)
    }

    @Test
    fun `turning Connected off says the weights are kept`() {
        showPreferences(consent = ConnectedConsent.Off)
        val note = "connected is off. your weights are kept for when you turn it back on."
        compose.onNodeWithText(note).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the language switch asks to change the filter`() {
        showPreferences()
        compose.onNodeWithText("only show posts in my languages").performScrollTo().performClick()
        assertEquals(listOf("filter false"), calls)
    }

    @Test
    fun `lists the languages the filter keeps`() {
        showPreferences()
        compose.onNodeWithText("keeps: en, ja").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the share switch shows only for on-device ranking`() {
        var state by mutableStateOf(ConnectedWeightsUiState(isLoading = false))
        compose.setContent {
            WiredTheme {
                ConnectedWeightsScreen(state = state, actions = actions)
            }
        }
        val others = ConnectedConsent.entries - ConnectedConsent.Device
        others.forEach { consent ->
            state = state.copy(preferences = ConnectedPreferences(consent))
            compose.onNodeWithText("carry my model to my other devices").assertDoesNotExist()
        }
        state = state.copy(preferences = ConnectedPreferences(ConnectedConsent.Device))
        compose.onNodeWithText("carry my model to my other devices").performScrollTo().assertIsOff()
        val note =
            "the model is 11 numbers about what you like. " +
                "sharing keeps them on your server so your other devices can use them."
        compose.onNodeWithText(note).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the share switch asks to change sharing`() {
        showPreferences(consent = ConnectedConsent.Device)
        compose.onNodeWithText("carry my model to my other devices").performScrollTo().performClick()
        assertEquals(listOf("share true"), calls)
    }

    @Test
    fun `the languages line opens the picker and saving asks to keep them`() {
        showPreferences()
        compose.onNodeWithText("keeps: en, ja").performScrollTo().performClick()
        compose.onNodeWithText("> languages to keep").assertIsDisplayed()
        click("save")
        compose.onNodeWithText("> languages to keep").assertDoesNotExist()
        assertEquals(listOf("languages [en, ja]"), calls)
    }

    @Test
    fun `the change button opens the picker and cancelling keeps the languages`() {
        showPreferences()
        compose.onNodeWithContentDescription("change languages").performScrollTo().performClick()
        click("cancel language change")
        compose.onNodeWithText("> languages to keep").assertDoesNotExist()
        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `without preferences the section is left out`() {
        showWeights()
        compose.onNodeWithText("> how much connected may learn").assertDoesNotExist()
        compose.onNodeWithText("only show posts in my languages").assertDoesNotExist()
    }
}
