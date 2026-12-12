package zone.thewired.droid.feature.admin.users

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.time.Instant

/** Draws the account screen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1400dp")
class UserScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme the screen is drawn in; changing it redraws. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** The sample account, with no policy on. */
    private val sample = SampleData.adminUserDetail("2")

    /** An account with one policy on and a registration reason. */
    private val detail =
        sample.copy(
            user =
                sample.user.copy(
                    policies = setOf(AdminPolicy.StripMedia),
                    registrationReason = "a friend runs this server",
                ),
        )

    /** Shows the screen holding [state] in the current theme. */
    private fun show(state: UserUiState = UserUiState(detail = detail, isLoading = false)) {
        val actions =
            UserActions(
                onBack = {},
                onRetry = {},
                onPerform = {},
                onTogglePolicy = {},
                onDismissError = {},
            )
        compose.setContent {
            WiredTheme(theme) {
                UserScreen(
                    state = state,
                    account = "@lain@wired.example",
                    now = Instant.fromEpochSeconds(1_800_000_000),
                    actions = actions,
                )
            }
        }
    }

    @Test
    fun `draws an account in every theme`() {
        show()
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/User_${next.name}.png")
        }
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `draws the question before a heavy action`() {
        show()
        compose.onNodeWithText("[delete account]").performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/User_confirm.png")
    }

    @Test
    fun `draws an account on a server without policies`() {
        val actions = listOf(AdminUserAction.Suspend, AdminUserAction.Limit, AdminUserAction.Sensitize)
        val plain = sample.copy(actions = actions, policies = emptyList())
        show(UserUiState(detail = plain, isLoading = false))
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/User_no_policies.png")
    }

    @Test
    fun `draws a gone account`() {
        show(UserUiState(isGone = true, isLoading = false))
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/User_gone.png")
    }
}
