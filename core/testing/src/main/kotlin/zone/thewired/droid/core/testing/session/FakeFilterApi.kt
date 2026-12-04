package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.protocol.session.FilterApi
import zone.thewired.droid.core.protocol.session.FilterDraft
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** A [FilterApi] whose answers a test sets and whose calls it can read back. */
public class FakeFilterApi : FilterApi {
    /** Every call so far, e.g. `delete 1`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [filters]. */
    public var filters: suspend () -> Outcome<List<ContentFilter>> = { UNSUPPORTED }

    /** The answer to [create]. */
    public var create: suspend (FilterDraft) -> Outcome<ContentFilter> = { UNSUPPORTED }

    /** The answer to [update]. */
    public var update: suspend (String, FilterDraft) -> Outcome<ContentFilter> = { _, _ -> UNSUPPORTED }

    /** The answer to [delete]. */
    public var delete: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    override suspend fun filters(): Outcome<List<ContentFilter>> {
        calls += "filters"
        return filters.invoke()
    }

    override suspend fun create(draft: FilterDraft): Outcome<ContentFilter> {
        calls += "create ${draft.title}"
        return create.invoke(draft)
    }

    override suspend fun update(
        filterId: String,
        draft: FilterDraft,
    ): Outcome<ContentFilter> {
        calls += "update $filterId ${draft.title}"
        return update.invoke(filterId, draft)
    }

    override suspend fun delete(filterId: String): Outcome<Unit> {
        calls += "delete $filterId"
        return delete.invoke(filterId)
    }
}
