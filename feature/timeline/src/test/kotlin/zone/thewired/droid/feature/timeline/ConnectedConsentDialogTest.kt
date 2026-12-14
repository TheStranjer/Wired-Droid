package zone.thewired.droid.feature.timeline

import androidx.activity.ComponentDialog
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

/** What the Connected consent question offers and reports. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h900dp")
class ConnectedConsentDialogTest {
    /** The Compose test rule. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The choices the dialog reported. */
    private val chosen = mutableListOf<ConnectedConsent>()

    /** How often the dialog put the question off. */
    private var postpones = 0

    /** Shows the dialog. */
    private fun show() {
        compose.setContent {
            WiredTheme {
                ConnectedConsentDialog(onChoose = { chosen += it }, onPostpone = { postpones++ })
            }
        }
    }

    @Test
    fun `offers the choices with Connected chosen`() {
        show()

        compose.onNodeWithText("> how connected works for you").assertIsDisplayed()
        compose.onNodeWithText("off").assertIsNotSelected()
        compose.onNodeWithText("connected").assertIsSelected()
        compose.onNodeWithText("learning").assertIsNotSelected()
    }

    @Test
    fun `on-device ranking is offered`() {
        show()

        compose
            .onNodeWithText("on this phone")
            .performScrollTo()
            .assertIsNotSelected()
            .performClick()
        compose.onNodeWithText("on this phone").assertIsSelected()
        compose.onNodeWithText("[save]").performClick()

        assertEquals(listOf(ConnectedConsent.Device), chosen)
    }

    @Test
    fun `saving gives the chosen consent`() {
        show()

        compose.onNodeWithText("learning").performScrollTo().performClick()
        compose.onNodeWithText("learning").assertIsSelected()
        compose.onNodeWithText("[save]").performClick()

        assertEquals(listOf(ConnectedConsent.Learning), chosen)
    }

    @Test
    fun `later and back put the question off`() {
        show()

        compose.onNodeWithText("[later]").performClick()
        compose.runOnUiThread {
            assertIs<ComponentDialog>(ShadowDialog.getLatestDialog()).onBackPressedDispatcher.onBackPressed()
        }
        compose.waitForIdle()

        assertEquals(2, postpones)
        assertEquals(emptyList(), chosen)
    }

    @Test
    fun `every consent has a name and an explanation`() {
        val names = ConnectedConsent.entries.map { it.nameRes() }
        val resources = names + ConnectedConsent.entries.map { it.explanationRes() }

        assertEquals(resources.size, resources.toSet().size)
        assertFalse(0 in resources)
    }
}
