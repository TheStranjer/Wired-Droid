package zone.thewired.droid.feature.settings.connected

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** How the language picker checks, limits and hands back languages. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ConnectedLanguagesDialogTest {
    /** The Compose test rule. */
    @get:Rule
    val compose = WiredComposeRule()

    /** Every list the picker was asked to save. */
    private val saved = mutableListOf<List<String>>()

    /** How many times the picker was cancelled. */
    private var dismissals = 0

    /** Shows the picker of a reader whose filter keeps [kept], on a phone set to [deviceLanguages]. */
    private fun show(
        kept: List<String> = listOf("en", "ja"),
        deviceLanguages: List<String> = listOf("fr"),
    ) {
        compose.setContent {
            WiredTheme {
                ConnectedLanguagesDialog(
                    kept = LanguageCodes(kept),
                    deviceLanguages = LanguageCodes(deviceLanguages),
                    onSave = { saved += it },
                    onDismiss = { dismissals++ },
                )
            }
        }
    }

    /** Scrolls the list to the row reading [label]. */
    private fun scrollTo(label: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(label))
    }

    @Test
    fun `starts with the kept languages checked`() {
        show()
        compose.onNodeWithText("English (en)").assertIsOn()
        compose.onNodeWithText("日本語 (ja)").assertIsOn()
        compose.onNodeWithText("français (fr)").assertIsOff()
        compose.onNodeWithText("2 of 20 picked").assertIsDisplayed()
    }

    @Test
    fun `saving gives the picked languages in order`() {
        show()
        compose.onNodeWithText("English (en)").performClick()
        compose.onNodeWithText("français (fr)").performClick()
        compose.onNodeWithContentDescription("save").performClick()
        assertEquals(listOf(listOf("ja", "fr")), saved)
    }

    @Test
    fun `no more than twenty can be picked`() {
        val kept = Locale.getISOLanguages().sorted().take(MAX_LANGUAGES)
        show(kept = kept)
        compose.onNodeWithText("20 of 20 picked").assertIsDisplayed()
        scrollTo("français (fr)")
        compose.onNodeWithText("français (fr)").assertIsNotEnabled()
        val first = "${languageName(kept.first())} (${kept.first()})"
        scrollTo(first)
        compose.onNodeWithText(first).assertIsEnabled().performClick()
        compose.onNodeWithText("19 of 20 picked").assertIsDisplayed()
        scrollTo("français (fr)")
        compose.onNodeWithText("français (fr)").assertIsEnabled()
    }

    @Test
    fun `nothing picked cannot be saved`() {
        show(kept = listOf("en"))
        compose.onNodeWithText("English (en)").performClick()
        compose.onNodeWithContentDescription("save").assertIsNotEnabled()
        assertEquals(emptyList<List<String>>(), saved)
    }

    @Test
    fun `cancel leaves without saving`() {
        show()
        compose.onNodeWithContentDescription("cancel language change").performClick()
        assertEquals(1, dismissals)
        assertEquals(emptyList<List<String>>(), saved)
    }
}
