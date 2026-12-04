package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.ListApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.TimelineList
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED
import zone.thewired.droid.core.testing.session.FakeDefaults.label

/** A [ListApi] whose answers a test sets and whose calls it can read back. */
public class FakeListApi : ListApi {
    /** Every call so far, e.g. `rename 7 pals`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [lists]. */
    public var lists: suspend () -> Outcome<List<TimelineList>> = { UNSUPPORTED }

    /** The answer to [create]. */
    public var create: suspend (String) -> Outcome<TimelineList> = { UNSUPPORTED }

    /** The answer to [rename]. */
    public var rename: suspend (String, String) -> Outcome<TimelineList> = { _, _ -> UNSUPPORTED }

    /** The answer to [delete]. */
    public var delete: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    /** The answer to [members]. */
    public var members: suspend (String, Cursor?) -> Outcome<Page<Author>> = { _, _ -> UNSUPPORTED }

    /** The answer to [addMember]. */
    public var addMember: suspend (String, String) -> Outcome<Unit> = { _, _ -> UNSUPPORTED }

    /** The answer to [removeMember]. */
    public var removeMember: suspend (String, String) -> Outcome<Unit> = { _, _ -> UNSUPPORTED }

    /** The answer to [followedAccounts]. */
    public var followedAccounts: suspend (String) -> Outcome<List<Author>> = { UNSUPPORTED }

    override suspend fun lists(): Outcome<List<TimelineList>> {
        calls += "lists"
        return lists.invoke()
    }

    override suspend fun create(title: String): Outcome<TimelineList> {
        calls += "create $title"
        return create.invoke(title)
    }

    override suspend fun rename(
        listId: String,
        title: String,
    ): Outcome<TimelineList> {
        calls += "rename $listId $title"
        return rename.invoke(listId, title)
    }

    override suspend fun delete(listId: String): Outcome<Unit> {
        calls += "delete $listId"
        return delete.invoke(listId)
    }

    override suspend fun members(
        listId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> {
        calls += "members $listId ${label(cursor)}"
        return members.invoke(listId, cursor)
    }

    override suspend fun addMember(
        listId: String,
        accountId: String,
    ): Outcome<Unit> {
        calls += "add $listId $accountId"
        return addMember.invoke(listId, accountId)
    }

    override suspend fun removeMember(
        listId: String,
        accountId: String,
    ): Outcome<Unit> {
        calls += "remove $listId $accountId"
        return removeMember.invoke(listId, accountId)
    }

    override suspend fun followedAccounts(query: String): Outcome<List<Author>> {
        calls += "followed $query"
        return followedAccounts.invoke(query)
    }
}
