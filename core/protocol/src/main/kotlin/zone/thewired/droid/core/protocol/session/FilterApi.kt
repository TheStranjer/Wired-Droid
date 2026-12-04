package zone.thewired.droid.core.protocol.session

/** The reader's content filters. */
public interface FilterApi {
    /** Every filter of the reader's, expired ones included. */
    public suspend fun filters(): Outcome<List<ContentFilter>>

    /** Creates the filter [draft] describes and answers it as saved. */
    public suspend fun create(draft: FilterDraft): Outcome<ContentFilter>

    /** Replaces the filter [filterId] with [draft] and answers it as saved. */
    public suspend fun update(
        filterId: String,
        draft: FilterDraft,
    ): Outcome<ContentFilter>

    /** Deletes the filter [filterId]. */
    public suspend fun delete(filterId: String): Outcome<Unit>
}
