package zone.thewired.droid.feature.profile

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Profile
import kotlin.test.Test
import kotlin.test.assertEquals

/** What tapping the avatar over the header image does. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileBannerTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val opened = mutableListOf<Pair<String, String>>()

    private fun show(profile: Profile) {
        val state =
            ProfileHeaderState.Loaded(
                profile = profile,
                relationship = null,
                isSelf = true,
                isFollowBusy = false,
            )
        val actions =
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
                onOpenImage = { url, description -> opened += url to description },
            )
        compose.setContent { WiredTheme(ThemeName.Wired) { ProfileHeader(state = state, actions = actions) } }
    }

    @Test
    fun `tapping the avatar opens it`() {
        val author = ProfileFixtures.author().copy(avatarUrl = "https://example.com/a.png")
        show(ProfileFixtures.profile(author = author))
        compose.onNodeWithContentDescription("Lain").performClick()
        assertEquals(listOf("https://example.com/a.png" to "Lain"), opened)
    }

    @Test
    fun `an avatar without an image is not clickable`() {
        show(ProfileFixtures.profile())
        compose.onNodeWithContentDescription("Lain").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
    }
}
