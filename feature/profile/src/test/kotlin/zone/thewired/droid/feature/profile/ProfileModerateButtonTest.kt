package zone.thewired.droid.feature.profile

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import kotlin.test.Test
import kotlin.test.assertEquals

/** When the `[moderate]` button shows, and what tapping it does. */
@RunWith(AndroidJUnit4::class)
class ProfileModerateButtonTest {
    /** Draws the button. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The capabilities of an account that may manage users. */
    private val staff = Capabilities(setOf(Capability.AdminUsers))

    /** Draws the button for an account with [capabilities]. */
    private fun show(
        capabilities: Capabilities = staff,
        isSelf: Boolean = false,
        onModerate: (() -> Unit)? = {},
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalAccountCapabilities provides capabilities) {
                WiredTheme { ProfileModerateButton(isSelf = isSelf, onModerate = onModerate) }
            }
        }
    }

    @Test
    fun `staff can moderate another account`() {
        var count = 0
        show(onModerate = { count++ })
        compose.onNodeWithText("[moderate]").performClick()
        compose.runOnIdle { assertEquals(1, count) }
    }

    @Test
    fun `no moderate button on the reader's own profile`() {
        show(isSelf = true)
        compose.onNodeWithText("[moderate]").assertDoesNotExist()
    }

    @Test
    fun `no moderate button for an ordinary account`() {
        show(capabilities = Capabilities.NONE)
        compose.onNodeWithText("[moderate]").assertDoesNotExist()
    }

    @Test
    fun `no moderate button without an admin page to open`() {
        show(onModerate = null)
        compose.onNodeWithText("[moderate]").assertDoesNotExist()
    }
}
