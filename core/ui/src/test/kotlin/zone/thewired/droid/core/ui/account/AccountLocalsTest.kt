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
import zone.thewired.droid.core.ui.emoji.EmojiChoice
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
        var shelf: EmojiShelf? = null
        compose.setContent {
            capabilities = LocalAccountCapabilities.current
            shelf = LocalCustomEmojis.current
            Text("probe")
        }
        compose.onNodeWithText("probe").assertIsDisplayed()
        assertEquals(Capabilities.NONE, capabilities)
        val empty = checkNotNull(shelf)
        assertTrue(empty.custom.isEmpty())
        assertTrue(empty.recent.isEmpty())
        // Outside the app there is nowhere to remember a pick, so it is dropped quietly.
        empty.onUsed(EmojiChoice("🔥", null))
    }
}
