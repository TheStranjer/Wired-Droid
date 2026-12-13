package zone.thewired.droid.feature.admin.frontends

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests what the frontends screen shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class FrontendsScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** What the screen asked for, in order. */
    private val asked = mutableListOf<String>()

    /** What the screen is shown. */
    private var shown by mutableStateOf(FrontendsUiState())

    /** Actions that record what they are asked. */
    private val actions =
        FrontendsActions(
            onBack = { asked += "back" },
            onRetry = { asked += "retry" },
            onInstall = { asked += "install ${it.name}" },
            onMakeDefault = { asked += "default ${it.name}" },
            onDismiss = { asked += "dismiss" },
        )

    /** Shows the screen as [state] holds it. */
    private fun show(
        state: FrontendsUiState = FrontendsUiState(frontends = FrontendsFixtures.frontends, isLoading = false),
    ) {
        shown = state
        compose.setContent {
            WiredTheme {
                FrontendsScreen(account = "@lain@wired.example", state = shown, actions = actions)
            }
        }
    }

    /** Presses the button labelled [label] inside the open question. */
    private fun answer(label: String) {
        compose.onNode(hasText(label) and hasAnyAncestor(isDialog())).performClick()
    }

    @Test
    fun `shows each frontend and what is installed`() {
        show()
        compose.onNodeWithText("> frontends").assertIsDisplayed()
        compose.onNodeWithText("pleroma-fe").assertIsDisplayed()
        compose.onNodeWithText("[installed]").assertIsDisplayed()
        compose.onAllNodesWithText("version stable").assertCountEquals(2)
        compose.onNodeWithText("installed: stable").assertIsDisplayed()
        compose.onNodeWithText("https://git.example/pleroma-fe").assertIsDisplayed()
        compose.onNodeWithText("admin-fe").assertIsDisplayed()
        compose.onNodeWithText("not installed").assertIsDisplayed()
        compose.onNodeWithText("this server knows no frontends.").assertDoesNotExist()
    }

    @Test
    fun `shows only what the server says about a frontend`() {
        val bare = FrontendsFixtures.adminFe.copy(ref = null, repository = null)
        show(FrontendsUiState(frontends = listOf(bare), isLoading = false))
        compose.onNodeWithText("admin-fe").assertIsDisplayed()
        compose.onNodeWithText("version stable").assertDoesNotExist()
        compose.onNodeWithText("installed: stable").assertDoesNotExist()
        compose.onNodeWithText("https://git.example/admin-fe").assertDoesNotExist()
    }

    @Test
    fun `back leaves`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), asked)
    }

    @Test
    fun `installing asks first`() {
        show()
        compose.onNodeWithText("[install]").performClick()
        compose.onNodeWithText("> install admin-fe?").assertIsDisplayed()
        compose.onNodeWithText("the server downloads and unpacks it. this can take a minute.").assertIsDisplayed()
        compose.onNodeWithText("[never mind]").performClick()
        compose.onNodeWithText("> install admin-fe?").assertDoesNotExist()
        assertEquals(emptyList<String>(), asked)
        compose.onNodeWithText("[install]").performClick()
        answer("[install]")
        compose.onNodeWithText("> install admin-fe?").assertDoesNotExist()
        assertEquals(listOf("install admin-fe"), asked)
    }

    @Test
    fun `an installed frontend can be reinstalled or made the default`() {
        show()
        compose.onAllNodesWithText("[reinstall]").assertCountEquals(1)
        compose.onAllNodesWithText("[make default]").assertCountEquals(1)
        compose.onNodeWithText("[reinstall]").performClick()
        compose.onNodeWithText("> install pleroma-fe?").assertIsDisplayed()
        answer("[reinstall]")
        compose.onNodeWithText("[make default]").performClick()
        compose.onNodeWithText("> make pleroma-fe the default?").assertIsDisplayed()
        compose.onNodeWithText("visitors of this server get it from now on.").assertIsDisplayed()
        answer("[make default]")
        compose.onNodeWithText("> make pleroma-fe the default?").assertDoesNotExist()
        assertEquals(listOf("install pleroma-fe", "default pleroma-fe"), asked)
    }

    @Test
    fun `the notice says what was done`() {
        show(FrontendsUiState(isLoading = false, notice = FrontendNotice.Installed("admin-fe")))
        compose.onNodeWithText("admin-fe is installed.").performClick()
        assertEquals(listOf("dismiss"), asked)
        shown = shown.copy(notice = FrontendNotice.MadeDefault("pleroma-fe"))
        compose.onNodeWithText("pleroma-fe is the default now.").assertIsDisplayed()
    }

    @Test
    fun `a failed load offers a retry`() {
        show(FrontendsUiState(isLoading = false, error = SessionError.Forbidden))
        compose.onNodeWithText("not allowed").assertIsDisplayed()
        compose.onNodeWithText("[retry]").performClick()
        compose.onNodeWithContentDescription("dismiss").performClick()
        assertEquals(listOf("retry", "dismiss"), asked)
    }

    @Test
    fun `a failed change keeps the list and offers no retry`() {
        show(
            FrontendsUiState(
                frontends = FrontendsFixtures.frontends,
                isLoading = false,
                error = SessionError.Forbidden,
            ),
        )
        compose.onNodeWithText("not allowed").assertIsDisplayed()
        compose.onNodeWithText("[retry]").assertDoesNotExist()
    }

    @Test
    fun `an empty server says so`() {
        show(FrontendsUiState(isLoading = false))
        compose.onNodeWithText("this server knows no frontends.").assertIsDisplayed()
    }

    @Test
    fun `a loading screen does not call the server empty`() {
        show(FrontendsUiState())
        compose.onNodeWithText("this server knows no frontends.").assertDoesNotExist()
    }

    @Test
    fun `buttons wait while busy`() {
        show(FrontendsUiState(frontends = FrontendsFixtures.frontends, isLoading = false, isBusy = true))
        compose.onNodeWithText("[install]").assertIsNotEnabled()
        compose.onNodeWithText("[reinstall]").assertIsNotEnabled()
        compose.onNodeWithText("[make default]").assertIsNotEnabled()
    }
}
