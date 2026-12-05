package zone.thewired.droid.protocol.activitypub.session

import kotlinx.serialization.json.JsonObject
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ReportApi
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** The path that files a report with the server's moderators. */
private const val REPORTS_PATH = "/api/v1/reports"

/** Reporting through the Mastodon client API; [ActivityPubProfiles] hands its reports to this. */
internal class ActivityPubReports(
    /** The client every call goes through. */
    private val api: ApiClient,
) : ReportApi {
    override suspend fun report(
        accountId: String,
        postIds: List<String>,
        comment: String,
        isForwarded: Boolean,
    ): Outcome<Unit> {
        val form =
            mapOf(
                "account_id" to listOf(accountId),
                "status_ids[]" to postIds,
                "comment" to listOf(comment),
                "forward" to listOf(isForwarded.toString()),
            )
        return api.post<JsonObject>(path = REPORTS_PATH, form = form).map { }
    }
}
