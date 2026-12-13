package zone.thewired.droid.protocol.activitypub.admin.mastodon

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.protocol.admin.AdminStat
import zone.thewired.droid.core.protocol.admin.AdminStatKind
import zone.thewired.droid.core.protocol.admin.AdminStatsApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.MASTODON_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import kotlin.time.Instant

/** Mastodon's dashboard measures. */
private const val MEASURES_PATH = "$MASTODON_ADMIN_ROOT/measures"

/** The stat each measure key stands for, in the order they are shown. */
private val MEASURE_KINDS: List<Pair<String, AdminStatKind>> =
    listOf(
        "active_users" to AdminStatKind.ActiveUsers,
        "new_users" to AdminStatKind.NewUsers,
        "interactions" to AdminStatKind.Interactions,
        "opened_reports" to AdminStatKind.OpenedReports,
        "resolved_reports" to AdminStatKind.ResolvedReports,
    )

/** Mastodon's stats, through [api]: its dashboard measures over a period. */
internal class MastodonAdminStats(
    /** Calls the server. */
    private val api: ApiClient,
) : AdminStatsApi {
    override suspend fun stats(
        since: Instant,
        until: Instant,
    ): Outcome<List<AdminStat>> {
        val body =
            JsonObject(
                mapOf(
                    "keys" to JsonArray(MEASURE_KINDS.map { (key, _) -> JsonPrimitive(key) }),
                    "start_at" to JsonPrimitive(since.utcDate()),
                    "end_at" to JsonPrimitive(until.utcDate()),
                ),
            )
        return api
            .postJson<List<MeasureEntity>>(path = MEASURES_PATH, body = body)
            .map { response ->
                val totals = response.body.associate { it.key to (it.total.toLongOrNull() ?: 0L) }
                MEASURE_KINDS.mapNotNull { (key, kind) ->
                    totals[key]?.let { AdminStat(kind = kind, value = it) }
                }
            }
    }
}

/** The UTC date of this moment, as Mastodon's measures take it: `2026-12-12`. */
internal fun Instant.utcDate(): String = toString().substringBefore('T')
