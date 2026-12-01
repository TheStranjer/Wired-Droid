package zone.thewired.droid.core.ui.account

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.protocol.Capabilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountLocalsTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `default to no capabilities and no emoji outside any provider`() {
        var capabilities: Capabilities? = null
        var isEmojiEmpty = false
        compose.setContent {
            capabilities = LocalAccountCapabilities.current
            isEmojiEmpty = LocalCustomEmojis.current.isEmpty()
            Text("probe")
        }
        compose.onNodeWithText("probe").assertIsDisplayed()
        assertEquals(Capabilities.NONE, capabilities)
        assertTrue(isEmojiEmpty)
    }
}
