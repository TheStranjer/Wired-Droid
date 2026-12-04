package zone.thewired.droid.core.protocol.session

/**
 * Reporting accounts and their posts to a server's moderators; part of [ProfileApi].
 */
public interface ReportApi {
    /**
     * Reports the account [accountId] to its server's moderators, with the posts [postIds] (maybe none) and the
     * reader's [comment]; [isForwarded] also sends the report to the account's own server when it is elsewhere.
     */
    public suspend fun report(
        accountId: String,
        postIds: List<String>,
        comment: String,
        isForwarded: Boolean,
    ): Outcome<Unit>
}
