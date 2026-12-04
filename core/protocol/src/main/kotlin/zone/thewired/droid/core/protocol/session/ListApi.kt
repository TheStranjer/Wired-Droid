package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Author

/** The reader's lists of accounts and who is on them. */
public interface ListApi {
    /** Every list of the reader's. */
    public suspend fun lists(): Outcome<List<TimelineList>>

    /** Creates a list called [title]. */
    public suspend fun create(title: String): Outcome<TimelineList>

    /** Renames the list [listId] to [title]. */
    public suspend fun rename(
        listId: String,
        title: String,
    ): Outcome<TimelineList>

    /** Deletes the list [listId]. */
    public suspend fun delete(listId: String): Outcome<Unit>

    /** One page of the accounts on the list [listId], starting at [cursor] or at the beginning when it is null. */
    public suspend fun members(
        listId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>>

    /** Puts the account [accountId] on the list [listId]; servers may require that the reader follows it. */
    public suspend fun addMember(
        listId: String,
        accountId: String,
    ): Outcome<Unit>

    /** Takes the account [accountId] off the list [listId]. */
    public suspend fun removeMember(
        listId: String,
        accountId: String,
    ): Outcome<Unit>

    /** Accounts the reader follows that match [query], to add to a list. */
    public suspend fun followedAccounts(query: String): Outcome<List<Author>>
}
