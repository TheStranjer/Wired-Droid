package zone.thewired.droid.feature.profile

import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileHeaderLoadingTest {
    @Test
    fun `a follow that ends frees the button and stores the relationship`() {
        val before =
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile(),
                relationship = ProfileFixtures.relationship(),
                isSelf = false,
                isFollowBusy = true,
            )
        val following = ProfileFixtures.relationship(isFollowing = true)
        val after = before.finishedFollow(updated = following)
        assertEquals(before.copy(relationship = following, isFollowBusy = false), after)
    }

    @Test
    fun `a follow that ends without an answer keeps the relationship`() {
        val before =
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile(),
                relationship = ProfileFixtures.relationship(),
                isSelf = false,
                isFollowBusy = true,
            )
        assertEquals(before.copy(isFollowBusy = false), before.finishedFollow(updated = null))
    }

    @Test
    fun `a follow that ends after the header was reloaded changes nothing`() {
        assertEquals(ProfileHeaderState.Loading, ProfileHeaderState.Loading.finishedFollow(updated = null))
    }
}
