package zone.thewired.droid.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Relationship
import kotlin.test.Test

/** The relationship line in each of its eight standings, and its open legend, in every theme. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ProfileRelationshipScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions =
        ProfileActions(
            onToggleFollow = {},
            onToggleMute = {},
            onToggleBlock = {},
            onEditProfile = {},
            onMessage = {},
            onMention = {},
            onOpenListens = {},
            onOpenFollowList = {},
            onAction = { _, _ -> },
            onRetry = {},
            onRefresh = {},
            onSelectFilter = {},
            onLinkClick = {},
        )

    private fun relationships(): List<Relationship> {
        val base = ProfileFixtures.relationship()
        return listOf(
            base,
            base.copy(isFollowing = true),
            base.copy(isFollowedBy = true),
            base.copy(isFollowing = true, isFollowedBy = true),
            base.copy(isRequested = true),
            base.copy(isBlocking = true),
            base.copy(isBlockedBy = true),
            base.copy(isBlocking = true, isBlockedBy = true),
        )
    }

    private fun show(theme: () -> ThemeName) {
        compose.setContent {
            WiredTheme(theme()) {
                Column(Modifier.background(WiredTheme.colors.background)) {
                    relationships().forEach { relationship ->
                        ProfileRelationship(
                            relationship = relationship,
                            handle = "@lain@example.com",
                            isBusy = false,
                            actions = actions,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `draws the eight standings in every theme`() {
        var theme by mutableStateOf(ThemeName.Wired)
        show { theme }
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/ProfileRelationship_${next.name}.png")
        }
    }

    @Test
    fun `draws the legend in every theme`() {
        var theme by mutableStateOf(ThemeName.Wired)
        compose.setContent {
            WiredTheme(theme) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    ProfileRelationship(
                        relationship = ProfileFixtures.relationship(),
                        handle = "@lain@example.com",
                        isBusy = false,
                        actions = actions,
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("what the relationship glyph means").performClick()
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            val image = "build/outputs/roborazzi/ProfileRelationshipLegend_${next.name}.png"
            compose.onNode(isDialog()).captureRoboImage(image)
        }
    }
}
