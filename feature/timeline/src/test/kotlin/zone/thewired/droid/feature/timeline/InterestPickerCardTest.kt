package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class InterestPickerCardTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val toggled = mutableListOf<String>()
    private var follows = 0
    private var skips = 0

    private val actions =
        TimelineActions(
            onSelectKind = {},
            onRefresh = {},
            onAction = { _, _ -> },
            onCompose = {},
            onShowNew = {},
            onScrobble = {},
            onToggleInterest = { toggled += it },
            onFollowInterests = { follows++ },
            onSkipInterests = { skips++ },
        )

    private fun show(picker: InterestPickerState) {
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    InterestPickerCard(picker = picker, actions = actions)
                }
            }
        }
    }

    @Test
    fun `offers the tags as toggles`() {
        show(InterestPickerState(tags = listOf("lain", "frieren")))
        compose.onNodeWithText("> pick a few interests").assertIsDisplayed()
        compose.onNodeWithContentDescription("#lain").assertIsDisplayed()
        compose.onNodeWithContentDescription("#lain").performClick()
        assertEquals(listOf("lain"), toggled)
    }

    @Test
    fun `follow waits for a pick`() {
        show(InterestPickerState(tags = listOf("lain")))
        compose.onNodeWithContentDescription("follow these").assertIsNotEnabled()
    }

    @Test
    fun `follows once something is picked`() {
        show(InterestPickerState(tags = listOf("lain"), chosen = setOf("lain")))
        compose.onNodeWithContentDescription("follow these").assertIsEnabled()
        compose.onNodeWithContentDescription("follow these").performClick()
        assertEquals(1, follows)
    }

    @Test
    fun `follow waits while following`() {
        show(InterestPickerState(tags = listOf("lain"), chosen = setOf("lain"), isFollowing = true))
        compose.onNodeWithContentDescription("follow these").assertIsNotEnabled()
    }

    @Test
    fun `skip hides it`() {
        show(InterestPickerState(tags = listOf("lain")))
        compose.onNodeWithContentDescription("skip").performClick()
        assertEquals(1, skips)
    }

    @Test
    fun `the interest picker`() {
        show(InterestPickerState(tags = listOf("lain", "frieren", "synthwave", "wired"), chosen = setOf("frieren")))
        compose.onRoot().captureRoboImage()
    }
}
