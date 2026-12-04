package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.AccountPostsFilter
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.ProfileApi
import zone.thewired.droid.core.protocol.session.ProfileEdit
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** A [ProfileApi] whose answers a test sets and whose calls it can read back. */
public class FakeProfileApi : ProfileApi {
    /** Every call so far, e.g. `profile 7`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [profile]. */
    public var profile: suspend (String) -> Outcome<Profile> = { UNSUPPORTED }

    /** The answer to [posts]. */
    public var posts: suspend (String, Cursor?) -> Outcome<Page<Post>> = { _, _ -> UNSUPPORTED }

    /** The answer to [posts] with a filter; by default it ignores the filter and answers as [posts] does. */
    public var filteredPosts: suspend (String, Cursor?, AccountPostsFilter) -> Outcome<Page<Post>> =
        // `this.posts.invoke` names the property; a bare `posts(...)` is the member function and would recurse.
        { accountId, cursor, _ -> this.posts.invoke(accountId, cursor) }

    /** The answer to [followers]. */
    public var followers: suspend (String, Cursor?) -> Outcome<Page<Author>> = { _, _ -> UNSUPPORTED }

    /** The answer to [following]. */
    public var following: suspend (String, Cursor?) -> Outcome<Page<Author>> = { _, _ -> UNSUPPORTED }

    /** The answer to [relationship]. */
    public var relationship: suspend (String) -> Outcome<Relationship> = { UNSUPPORTED }

    /** The answer to [setFollowing]. */
    public var setFollowing: suspend (String, Boolean) -> Outcome<Relationship> = { _, _ -> UNSUPPORTED }

    /** The answer to [setMuting]. */
    public var setMuting: suspend (String, Boolean) -> Outcome<Relationship> = { _, _ -> UNSUPPORTED }

    /** The answer to [setBlocking]. */
    public var setBlocking: suspend (String, Boolean) -> Outcome<Relationship> = { _, _ -> UNSUPPORTED }

    /** The answer to [report]. */
    public var report: suspend (String, List<String>, String, Boolean) -> Outcome<Unit> = { _, _, _, _ -> UNSUPPORTED }

    /** The answer to [editableProfile]. */
    public var editableProfile: suspend () -> Outcome<EditableProfile> = { UNSUPPORTED }

    /** The answer to [updateProfile]. */
    public var updateProfile: suspend (ProfileEdit) -> Outcome<Profile> = { UNSUPPORTED }

    override suspend fun profile(accountId: String): Outcome<Profile> {
        calls += "profile $accountId"
        return profile.invoke(accountId)
    }

    override suspend fun editableProfile(): Outcome<EditableProfile> {
        calls += "editableProfile"
        return editableProfile.invoke()
    }

    override suspend fun updateProfile(edit: ProfileEdit): Outcome<Profile> {
        calls += "updateProfile ${edit.displayName}"
        return updateProfile.invoke(edit)
    }

    override suspend fun posts(
        accountId: String,
        cursor: Cursor?,
        filter: AccountPostsFilter,
    ): Outcome<Page<Post>> {
        val suffix = if (filter == AccountPostsFilter.WithReplies) "" else " ${filter.name}"
        calls += "posts $accountId ${FakeDefaults.label(cursor)}$suffix"
        return filteredPosts.invoke(accountId, cursor, filter)
    }

    override suspend fun followers(
        accountId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> {
        calls += "followers $accountId ${FakeDefaults.label(cursor)}"
        return followers.invoke(accountId, cursor)
    }

    override suspend fun following(
        accountId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> {
        calls += "following $accountId ${FakeDefaults.label(cursor)}"
        return following.invoke(accountId, cursor)
    }

    override suspend fun relationship(accountId: String): Outcome<Relationship> {
        calls += "relationship $accountId"
        return relationship.invoke(accountId)
    }

    override suspend fun setFollowing(
        accountId: String,
        follow: Boolean,
    ): Outcome<Relationship> {
        calls += "setFollowing $accountId $follow"
        return setFollowing.invoke(accountId, follow)
    }

    override suspend fun setMuting(
        accountId: String,
        mute: Boolean,
    ): Outcome<Relationship> {
        calls += "setMuting $accountId $mute"
        return setMuting.invoke(accountId, mute)
    }

    override suspend fun setBlocking(
        accountId: String,
        block: Boolean,
    ): Outcome<Relationship> {
        calls += "setBlocking $accountId $block"
        return setBlocking.invoke(accountId, block)
    }

    override suspend fun report(
        accountId: String,
        postIds: List<String>,
        comment: String,
        isForwarded: Boolean,
    ): Outcome<Unit> {
        // The comment is the reader's text, so it stays out of the record.
        calls += "report $accountId ${postIds.joinToString(separator = ",")} $isForwarded"
        return report.invoke(accountId, postIds, comment, isForwarded)
    }
}
