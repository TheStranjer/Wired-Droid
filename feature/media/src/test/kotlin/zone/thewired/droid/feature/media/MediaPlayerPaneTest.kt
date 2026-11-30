package zone.thewired.droid.feature.media

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MediaPlayerPaneTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val factory = MediaFixtures.RecordingPlayerFactory()
    private var isShown by mutableStateOf(true)

    private fun show() {
        compose.setContent {
            WiredTheme {
                if (isShown) {
                    MediaPlayerPane(
                        media = MediaFixtures.attachment(type = MediaType.Video),
                        playerFactory = factory,
                    )
                }
            }
        }
    }

    @Test
    fun `releases the player when the page leaves the screen`() {
        show()
        compose.onNodeWithContentDescription("play").performClick()
        compose.waitForIdle()
        val player = factory.players.single()
        assertFalse(player.isReleased)
        isShown = false
        compose.waitForIdle()
        assertTrue(player.isReleased)
    }

    @Test
    fun `makes no player for a page that was never played`() {
        show()
        isShown = false
        compose.waitForIdle()
        assertEquals(emptyList(), factory.players)
    }
}
