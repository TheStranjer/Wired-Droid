package zone.thewired.droid.feature.admin.users

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasProgressBarRangeInfo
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
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** Tests what the account screen shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h2000dp")
class UserScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The account on show unless a test says otherwise. */
    private val detail = SampleData.adminUserDetail("2")

    /** The account's handle. */
    private val handle =
        detail.user.author.handle
            .toString()

    /** What the screen asked for, in order. */
    private val calls = mutableListOf<String>()

    /** What the screen can ask for; a test may swap it while the screen is up. */
    private var actions by mutableStateOf(
        UserActions(
            onBack = { calls += "back" },
            onRetry = { calls += "retry" },
            onPerform = { calls += "perform ${it.name}" },
            onTogglePolicy = { calls += "toggle ${it.name}" },
            onDismissError = { calls += "dismiss" },
        ),
    )

    /** Shows the screen holding [state]. */
    private fun show(state: UserUiState = UserUiState(detail = detail, isLoading = false)) {
        compose.setContent {
            WiredTheme {
                UserScreen(
                    state = state,
                    account = "@lain@wired.example",
                    now = Instant.fromEpochSeconds(1_800_000_000),
                    actions = actions,
                )
            }
        }
    }

    /** Taps what says [text]. */
    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
    }

    @Test
    fun `shows who the account is`() {
        show()
        compose.onNodeWithText(handle).assertIsDisplayed()
        compose.onNodeWithText("admin name: user2").assertIsDisplayed()
        compose.onNodeWithText("email: user2@example.social").assertIsDisplayed()
        compose.onNodeWithText("joined").assertIsDisplayed()
        compose.onNodeWithText("why they signed up:", substring = true).assertDoesNotExist()
    }

    @Test
    fun `shows the badges and why they signed up`() {
        val user = detail.user.copy(isAdmin = true, registrationReason = "to post")
        show(UserUiState(detail = detail.copy(user = user), isLoading = false))
        compose.onNodeWithText("[admin]").assertIsDisplayed()
        compose.onNodeWithText("why they signed up: to post").assertIsDisplayed()
    }

    @Test
    fun `leaves out a missing email and a blank reason`() {
        val user = detail.user.copy(email = null, registrationReason = " ")
        show(UserUiState(detail = detail.copy(user = user), isLoading = false))
        compose.onNodeWithText("email:", substring = true).assertDoesNotExist()
        compose.onNodeWithText("why they signed up:", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a light action runs at once`() {
        show()
        tap("[make moderator]")
        assertEquals(listOf("perform GrantModerator"), calls)
        compose.onNodeWithText("[go ahead]").assertDoesNotExist()
    }

    @Test
    fun `a heavy action asks first`() {
        show()
        tap("[delete account]")
        compose.onNodeWithText("> delete account").assertIsDisplayed()
        compose
            .onNodeWithText("this changes $handle for everyone who uses this server. go ahead?")
            .assertIsDisplayed()
        tap("[never mind]")
        compose.onNodeWithText("> delete account").assertDoesNotExist()
        assertEquals(emptyList<String>(), calls)
        tap("[delete account]")
        tap("[go ahead]")
        compose.onNodeWithText("> delete account").assertDoesNotExist()
        assertEquals(listOf("perform Delete"), calls)
    }

    @Test
    fun `policies show which are on and toggle`() {
        val user = detail.user.copy(policies = setOf(AdminPolicy.StripMedia))
        show(UserUiState(detail = detail.copy(user = user), isLoading = false))
        compose.onNodeWithText("[media stripped]").assertIsSelected()
        compose.onNodeWithText("[posts made unlisted]").assertIsNotSelected()
        tap("[posts made unlisted]")
        assertEquals(listOf("toggle ForceUnlisted"), calls)
    }

    @Test
    fun `servers without policies show none`() {
        show(UserUiState(detail = detail.copy(policies = emptyList()), isLoading = false))
        compose.onNodeWithText("> actions").assertIsDisplayed()
        compose.onNodeWithText("> policies").assertDoesNotExist()
    }

    @Test
    fun `an account with nothing to do says so`() {
        show(UserUiState(detail = detail.copy(actions = emptyList()), isLoading = false))
        compose.onNodeWithText("nothing to do here.").assertIsDisplayed()
        compose.onNodeWithText("[delete account]").assertDoesNotExist()
    }

    @Test
    fun `buttons are disabled while busy`() {
        show(UserUiState(detail = detail, isLoading = false, isBusy = true))
        listOf("[deactivate]", "[make moderator]", "[delete account]", "[media stripped]")
            .forEach { compose.onNodeWithText(it).assertIsNotEnabled() }
    }

    @Test
    fun `a gone account says so`() {
        show(UserUiState(isGone = true, isLoading = false))
        compose.onNodeWithText("this account is gone.").assertIsDisplayed()
        compose.onNodeWithText("> about").assertDoesNotExist()
    }

    @Test
    fun `a failed load offers a retry`() {
        show(UserUiState(isLoading = false, error = SessionError.NotFound))
        tap("[retry]")
        tap("[dismiss]")
        assertEquals(listOf("retry", "dismiss"), calls)
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
    }

    @Test
    fun `a failed action offers no retry`() {
        show(UserUiState(detail = detail, isLoading = false, error = SessionError.Forbidden))
        compose.onNodeWithText("[retry]").assertDoesNotExist()
        tap("[dismiss]")
        assertEquals(listOf("dismiss"), calls)
    }

    @Test
    fun `loading shows a spinner`() {
        show(UserUiState())
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
        compose.onNodeWithText("> about").assertDoesNotExist()
    }

    @Test
    fun `the account row opens the profile when the app has one`() {
        show()
        tap(handle)
        assertEquals(emptyList<String>(), calls)
        actions = actions.copy(onOpenProfile = { calls += it })
        compose.waitForIdle()
        tap(handle)
        assertEquals(listOf("2"), calls)
    }

    @Test
    fun `back leaves`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), calls)
    }
}
