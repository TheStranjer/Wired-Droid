package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.navigation.entries.imageViewEntry
import kotlin.test.Test

/** What the single image destination shows, and where going back from it leads. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImageViewEntryTest {
    /** Shows the screen and prints what was on it when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** Shows an image view on top of a plain first screen. */
    private fun showImageView() {
        compose.setContent {
            val backStack = remember { mutableStateListOf<NavKey>(SignIn, ImageView("https://x.test/a.png", "Lain")) }
            val navigator = remember { Navigator(backStack) }
            WiredTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = navigator::back,
                    entryProvider =
                        entryProvider<NavKey> {
                            entry<SignIn> { Text("first screen") }
                            imageViewEntry(navigator, null)
                        },
                )
            }
        }
    }

    @Test
    fun `an image view shows the viewer`() {
        showImageView()
        compose.onNodeWithText("> media 1/1").assertIsDisplayed()
        compose.onNodeWithText("Lain").assertIsDisplayed()
    }

    @Test
    fun `an image view closes by going back`() {
        showImageView()
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("first screen").assertIsDisplayed()
    }
}
