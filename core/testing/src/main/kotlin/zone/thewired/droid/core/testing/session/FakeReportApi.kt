package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ReportApi
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** A [ReportApi] whose answer a test sets and whose calls it can read back; the part [FakeProfileApi] builds on. */
public open class FakeReportApi : ReportApi {
    /** Every call so far, e.g. `report 7 p1 false`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [report]. */
    public var report: suspend (String, List<String>, String, Boolean) -> Outcome<Unit> = { _, _, _, _ -> UNSUPPORTED }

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
