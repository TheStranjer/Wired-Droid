package zone.thewired.droid.feature.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Relationship
import kotlin.test.Test
import kotlin.test.assertEquals

/** The relationship line of another account's profile: its glyph, its menu and its legend. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ProfileRelationshipTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var follows = 0
    private var blocks = 0

    private val actions =
        ProfileActions(
            onToggleFollow = { follows++ },
            onToggleMute = {},
            onToggleBlock = { blocks++ },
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

    private fun show(
        relationship: Relationship = ProfileFixtures.relationship(),
        isBusy: Boolean = false,
    ) {
        compose.setContent {
            WiredTheme {
                ProfileRelationship(
                    relationship = relationship,
                    handle = "@lain@example.com",
                    isBusy = isBusy,
                    actions = actions,
                )
            }
        }
    }

    private fun blocking(
        isBlocking: Boolean = false,
        isBlockedBy: Boolean = false,
    ) = ProfileFixtures.relationship().copy(isBlocking = isBlocking, isBlockedBy = isBlockedBy)

    private fun glyph(sentence: String) = compose.onNodeWithContentDescription(sentence)

    private fun openMenu(sentence: String) {
        glyph(sentence).performClick()
        compose.onNodeWithText(sentence).assertIsDisplayed()
    }

    private fun inDialog(text: String) = compose.onNode(hasText(text) and hasAnyAncestor(isDialog()))

    private fun assertEntries(
        shown: List<String>,
        hidden: List<String>,
    ) {
        shown.forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        hidden.forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun `the line names itself and the glyph states the standing`() {
        show()
        compose.onNodeWithText("relationship").assertIsDisplayed()
        compose.onNodeWithText(":").assertIsDisplayed()
        glyph(NEITHER).assertIsDisplayed()
    }

    @Test
    fun `nobody following offers follow and block`() {
        show()
        openMenu(NEITHER)
        assertEntries(shown = listOf("follow", "block"), hidden = listOf("unfollow", "unblock", CANCEL))
    }

    @Test
    fun `a follower of the reader offers follow and block`() {
        show(ProfileFixtures.relationship(isFollowedBy = true))
        openMenu("they follow you; you don’t follow them")
        assertEntries(shown = listOf("follow", "block"), hidden = listOf("unfollow", "unblock", CANCEL))
    }

    @Test
    fun `following offers unfollow and block`() {
        show(ProfileFixtures.relationship(isFollowing = true))
        openMenu(FOLLOWING)
        assertEntries(shown = listOf("unfollow", "block"), hidden = listOf("follow", "unblock", CANCEL))
    }

    @Test
    fun `mutuals offer unfollow and block`() {
        show(ProfileFixtures.relationship(isFollowing = true, isFollowedBy = true))
        openMenu("you follow each other")
        assertEntries(shown = listOf("unfollow", "block"), hidden = listOf("follow", "unblock", CANCEL))
    }

    @Test
    fun `a waiting request offers to cancel it and block`() {
        show(ProfileFixtures.relationship(isRequested = true))
        openMenu(REQUESTED)
        assertEntries(shown = listOf(CANCEL, "block"), hidden = listOf("follow", "unfollow", "unblock"))
    }

    @Test
    fun `blocking offers unblock only`() {
        show(blocking(isBlocking = true))
        openMenu("you block them")
        assertEntries(shown = listOf("unblock"), hidden = listOf("follow", "unfollow", CANCEL, "block"))
    }

    @Test
    fun `a mutual block offers unblock only`() {
        show(blocking(isBlocking = true, isBlockedBy = true))
        openMenu("you block each other")
        assertEntries(shown = listOf("unblock"), hidden = listOf("follow", "unfollow", CANCEL, "block"))
    }

    @Test
    fun `being blocked offers block only`() {
        show(blocking(isBlockedBy = true))
        openMenu("they block you")
        assertEntries(shown = listOf("block"), hidden = listOf("follow", "unfollow", CANCEL, "unblock"))
    }

    @Test
    fun `a stray tap on the glyph changes nothing`() {
        show(ProfileFixtures.relationship(isFollowing = true))
        glyph(FOLLOWING).performClick()
        assertEquals(0, follows)
        assertEquals(0, blocks)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `follow takes one tap and closes the menu`() {
        show()
        openMenu(NEITHER)
        compose.onNodeWithText("follow").performClick()
        assertEquals(1, follows)
        compose.onNodeWithText("block").assertDoesNotExist()
    }

    @Test
    fun `cancelling a request takes one tap`() {
        show(ProfileFixtures.relationship(isRequested = true))
        openMenu(REQUESTED)
        compose.onNodeWithText(CANCEL).performClick()
        assertEquals(1, follows)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `unfollow asks first and only then toggles the follow`() {
        show(ProfileFixtures.relationship(isFollowing = true))
        openMenu(FOLLOWING)
        compose.onNodeWithText("unfollow").performClick()
        compose.onNodeWithText("> unfollow @lain@example.com?").assertIsDisplayed()
        assertEquals(0, follows)
        inDialog("[unfollow]").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(1, follows)
    }

    @Test
    fun `cancelling the unfollow question keeps following`() {
        show(ProfileFixtures.relationship(isFollowing = true))
        openMenu(FOLLOWING)
        compose.onNodeWithText("unfollow").performClick()
        compose.onNodeWithText("[cancel unfollow]").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(0, follows)
    }

    @Test
    fun `block asks first`() {
        show()
        openMenu(NEITHER)
        compose.onNodeWithText("block").performClick()
        compose.onNodeWithText("> block @lain@example.com?").assertIsDisplayed()
        compose.onNodeWithText("they can’t follow you or see your posts, and you won’t see theirs.").assertIsDisplayed()
        assertEquals(0, blocks)
        inDialog("[block]").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(1, blocks)
    }

    @Test
    fun `cancelling the block question does not block`() {
        show()
        openMenu(NEITHER)
        compose.onNodeWithText("block").performClick()
        compose.onNodeWithText("[cancel block]").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(0, blocks)
    }

    @Test
    fun `unblock takes one tap`() {
        show(blocking(isBlocking = true))
        openMenu("you block them")
        compose.onNodeWithText("unblock").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(1, blocks)
    }

    @Test
    fun `the help mark opens the legend with eight rows and closes it`() {
        show()
        compose.onNodeWithContentDescription("what the relationship glyph means").performClick()
        inDialog("> relationship glyphs").assertIsDisplayed()
        RelationshipStanding.entries.forEach { standing ->
            val sentence = LEGEND_SENTENCES.getValue(standing)
            inDialog(sentence).assertIsDisplayed()
            compose.onNode(hasContentDescription(sentence) and hasAnyAncestor(isDialog())).assertIsDisplayed()
        }
        inDialog("a block shows only when the other server tells yours").assertIsDisplayed()
        inDialog("[close]").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `the glyph is off while a change is busy`() {
        show(isBusy = true)
        glyph(NEITHER).assertIsNotEnabled().performClick()
        compose.onNodeWithText("follow").assertDoesNotExist()
    }

    @Test
    fun `a muted account keeps the dim word`() {
        show(ProfileFixtures.relationship().copy(isMuting = true))
        compose.onNodeWithText("muted").assertIsDisplayed()
    }

    @Test
    fun `an account that is not muted has no word`() {
        show()
        compose.onNodeWithText("muted").assertDoesNotExist()
    }

    private companion object {
        /** The words of a standing with nobody following. */
        const val NEITHER = "neither of you follows the other"

        /** The words of a standing that follows. */
        const val FOLLOWING = "you follow them; they don’t follow you"

        /** The words of a standing with a waiting request. */
        const val REQUESTED = "you asked to follow them; no answer yet"

        /** The menu line that takes a request back. */
        const val CANCEL = "cancel follow request"

        /** The words of each standing, in the order of the legend. */
        val LEGEND_SENTENCES: Map<RelationshipStanding, String> =
            mapOf(
                RelationshipStanding.None to NEITHER,
                RelationshipStanding.Following to FOLLOWING,
                RelationshipStanding.FollowedBy to "they follow you; you don’t follow them",
                RelationshipStanding.Mutual to "you follow each other",
                RelationshipStanding.Requested to REQUESTED,
                RelationshipStanding.Blocking to "you block them",
                RelationshipStanding.BlockedBy to "they block you",
                RelationshipStanding.MutualBlock to "you block each other",
            )
    }
}
