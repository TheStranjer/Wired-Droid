package zone.thewired.droid.feature.profile

import androidx.annotation.StringRes
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.model.Relationship

/** How the reader and another account stand, as one of the eight relationship glyphs shows it. */
internal enum class RelationshipStanding(
    /** The drawing that shows this standing. */
    val glyph: Glyph,
    /** The words that say this standing. */
    @StringRes val sentence: Int,
) {
    /** Neither follows the other. */
    None(Glyph.RelationNone, R.string.profile_standing_none),

    /** The reader follows the account; it does not follow back. */
    Following(Glyph.RelationFollowing, R.string.profile_standing_following),

    /** The account follows the reader; the reader does not follow back. */
    FollowedBy(Glyph.RelationFollowedBy, R.string.profile_standing_followed_by),

    /** They follow each other. */
    Mutual(Glyph.RelationMutual, R.string.profile_standing_mutual),

    /** The reader asked to follow and has no answer yet. */
    Requested(Glyph.RelationRequested, R.string.profile_standing_requested),

    /** The reader blocks the account. */
    Blocking(Glyph.RelationBlocking, R.string.profile_standing_blocking),

    /** The account blocks the reader. */
    BlockedBy(Glyph.RelationBlockedBy, R.string.profile_standing_blocked_by),

    /** They block each other. */
    MutualBlock(Glyph.RelationMutualBlock, R.string.profile_standing_mutual_block),
}

/** Whether this standing involves a block, whoever blocks whom. */
internal val RelationshipStanding.isBlock: Boolean
    get() =
        this == RelationshipStanding.Blocking ||
            this == RelationshipStanding.BlockedBy ||
            this == RelationshipStanding.MutualBlock

/** Whether the reader follows the account, which lights the glyph. */
internal val RelationshipStanding.isLit: Boolean
    get() = this == RelationshipStanding.Following || this == RelationshipStanding.Mutual

/** How the reader and the account of [this] stand: a block, if there is one, outranks the follows. */
internal fun Relationship.standing(): RelationshipStanding = blockStanding() ?: followStanding()

/** The standing that the blocks of [this] make, or null when nobody blocks. */
private fun Relationship.blockStanding(): RelationshipStanding? =
    when {
        isBlocking && isBlockedBy -> RelationshipStanding.MutualBlock
        isBlocking -> RelationshipStanding.Blocking
        isBlockedBy -> RelationshipStanding.BlockedBy
        else -> null
    }

/** The standing that the follows and the request of [this] make. */
private fun Relationship.followStanding(): RelationshipStanding =
    when {
        isFollowing && isFollowedBy -> RelationshipStanding.Mutual
        isFollowing -> RelationshipStanding.Following
        isRequested -> RelationshipStanding.Requested
        isFollowedBy -> RelationshipStanding.FollowedBy
        else -> RelationshipStanding.None
    }
