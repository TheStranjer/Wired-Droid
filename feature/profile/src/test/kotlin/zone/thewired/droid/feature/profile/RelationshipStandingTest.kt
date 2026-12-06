package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.model.Relationship
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** How the five facts of a relationship become one of the eight standings. */
class RelationshipStandingTest {
    private fun standing(
        isFollowing: Boolean = false,
        isFollowedBy: Boolean = false,
        isRequested: Boolean = false,
        isBlocking: Boolean = false,
        isBlockedBy: Boolean = false,
    ): RelationshipStanding =
        Relationship(
            accountId = "7",
            isFollowing = isFollowing,
            isFollowedBy = isFollowedBy,
            isRequested = isRequested,
            isBlocking = isBlocking,
            isMuting = false,
            isBlockedBy = isBlockedBy,
        ).standing()

    @Test
    fun `nothing at all is none`() = assertEquals(RelationshipStanding.None, standing())

    @Test
    fun `following alone is following`() = assertEquals(RelationshipStanding.Following, standing(isFollowing = true))

    @Test
    fun `being followed alone is followed by`() =
        assertEquals(RelationshipStanding.FollowedBy, standing(isFollowedBy = true))

    @Test
    fun `following each other is mutual`() =
        assertEquals(RelationshipStanding.Mutual, standing(isFollowing = true, isFollowedBy = true))

    @Test
    fun `a waiting request is requested`() = assertEquals(RelationshipStanding.Requested, standing(isRequested = true))

    @Test
    fun `a request outranks being followed`() =
        assertEquals(RelationshipStanding.Requested, standing(isRequested = true, isFollowedBy = true))

    @Test
    fun `following outranks a request`() =
        assertEquals(RelationshipStanding.Following, standing(isFollowing = true, isRequested = true))

    @Test
    fun `blocking alone is blocking`() = assertEquals(RelationshipStanding.Blocking, standing(isBlocking = true))

    @Test
    fun `being blocked alone is blocked by`() =
        assertEquals(RelationshipStanding.BlockedBy, standing(isBlockedBy = true))

    @Test
    fun `blocking each other is a mutual block`() =
        assertEquals(RelationshipStanding.MutualBlock, standing(isBlocking = true, isBlockedBy = true))

    @Test
    fun `blocking outranks following`() =
        assertEquals(
            RelationshipStanding.Blocking,
            standing(isBlocking = true, isFollowing = true, isFollowedBy = true, isRequested = true),
        )

    @Test
    fun `being blocked outranks being followed`() =
        assertEquals(RelationshipStanding.BlockedBy, standing(isBlockedBy = true, isFollowedBy = true))

    @Test
    fun `a mutual block outranks everything`() =
        assertEquals(
            RelationshipStanding.MutualBlock,
            standing(
                isFollowing = true,
                isFollowedBy = true,
                isRequested = true,
                isBlocking = true,
                isBlockedBy = true,
            ),
        )

    @Test
    fun `exactly the three block standings are blocks`() {
        val blocks = RelationshipStanding.entries.filter { it.isBlock }
        assertEquals(
            listOf(RelationshipStanding.Blocking, RelationshipStanding.BlockedBy, RelationshipStanding.MutualBlock),
            blocks,
        )
    }

    @Test
    fun `exactly following and mutual are lit`() {
        val lit = RelationshipStanding.entries.filter { it.isLit }
        assertEquals(listOf(RelationshipStanding.Following, RelationshipStanding.Mutual), lit)
        assertFalse(RelationshipStanding.Requested.isLit)
    }

    @Test
    fun `every standing has its own glyph and sentence`() {
        assertEquals(
            8,
            RelationshipStanding.entries
                .map { it.glyph }
                .toSet()
                .size,
        )
        assertEquals(
            8,
            RelationshipStanding.entries
                .map { it.sentence }
                .toSet()
                .size,
        )
        assertEquals(Glyph.RelationNone, RelationshipStanding.None.glyph)
    }
}
