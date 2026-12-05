package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.Relationship

/**
 * Reading accounts, following, muting, blocking and reporting them, and changing your own.
 */
public interface ProfileApi :
    ReportApi,
    PostingDefaultsApi {
    /** The profile of the account [accountId]. */
    public suspend fun profile(accountId: String): Outcome<Profile>

    /**
     * One page of the posts of the account [accountId] that [filter] lets through, starting at [cursor] or at
     * the newest.
     */
    public suspend fun posts(
        accountId: String,
        cursor: Cursor?,
        filter: AccountPostsFilter = AccountPostsFilter.WithReplies,
    ): Outcome<Page<Post>>

    /** One page of the accounts that follow the account [accountId], starting at [cursor] or at the newest. */
    public suspend fun followers(
        accountId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>>

    /** One page of the accounts the account [accountId] follows, starting at [cursor] or at the newest. */
    public suspend fun following(
        accountId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>>

    /** How the signed-in account relates to the account [accountId]. */
    public suspend fun relationship(accountId: String): Outcome<Relationship>

    /** The signed-in account's profile in its editable, plain-text form. */
    public suspend fun editableProfile(): Outcome<EditableProfile>

    /** Saves [edit] as the signed-in account's profile and returns the profile as the server now shows it. */
    public suspend fun updateProfile(edit: ProfileEdit): Outcome<Profile>

    /** Follows the account [accountId] when [follow] is true, unfollows it otherwise. */
    public suspend fun setFollowing(
        accountId: String,
        follow: Boolean,
    ): Outcome<Relationship>

    /** Mutes the account [accountId] when [mute] is true, unmutes it otherwise; answers the new relationship. */
    public suspend fun setMuting(
        accountId: String,
        mute: Boolean,
    ): Outcome<Relationship>

    /** Blocks the account [accountId] when [block] is true, unblocks it otherwise; answers the new relationship. */
    public suspend fun setBlocking(
        accountId: String,
        block: Boolean,
    ): Outcome<Relationship>
}
