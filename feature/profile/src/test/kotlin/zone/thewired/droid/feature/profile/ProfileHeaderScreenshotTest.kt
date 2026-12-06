package zone.thewired.droid.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileHeaderScreenshotTest {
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

    @Test
    fun `draws a profile that hides its counts and lists in every theme`() {
        val profile =
            ProfileFixtures.profile().copy(
                followersCount = 0,
                followingCount = 0,
                isFollowersCountHidden = true,
                isFollowingCountHidden = true,
                areFollowersHidden = true,
                areFollowsHidden = true,
            )
        val state =
            ProfileHeaderState.Loaded(profile = profile, relationship = null, isSelf = true, isFollowBusy = false)
        var theme by mutableStateOf(ThemeName.Wired)
        compose.setContent {
            WiredTheme(theme) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    ProfileHeader(state = state, actions = actions)
                }
            }
        }
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/ProfileHiddenCounts_${next.name}.png")
        }
    }
}
