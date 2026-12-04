package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.protocol.session.FilterApi
import zone.thewired.droid.core.protocol.session.FilterDraft
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.LegacyFilterEntity
import zone.thewired.droid.protocol.activitypub.mapping.toContentFilter
import zone.thewired.droid.protocol.activitypub.mapping.toWire

/** The path of the v1 filter API. */
private const val LEGACY_FILTERS_PATH = "/api/v1/filters"

/**
 * Content filters through the v1 filter API, for servers without [Capability.FilterGroups]: one phrase per filter,
 * and no account context. A draft with other than one keyword, or with no context the API knows, is unsupported.
 */
internal class LegacyFilters(
    /** The client every call goes through. */
    private val api: ApiClient,
) : FilterApi {
    /** The failure for a draft the v1 API cannot hold. */
    private val unsupported = Outcome.Failure(SessionError.Unsupported(capability = Capability.FilterGroups))

    override suspend fun filters(): Outcome<List<ContentFilter>> =
        api
            .get<List<LegacyFilterEntity>>(LEGACY_FILTERS_PATH)
            .map { response -> response.body.map { it.toContentFilter() } }

    override suspend fun create(draft: FilterDraft): Outcome<ContentFilter> {
        val body = draft.toLegacyJson(isUpdate = false) ?: return unsupported
        return api
            .postJson<LegacyFilterEntity>(path = LEGACY_FILTERS_PATH, body = body)
            .map { it.body.toContentFilter() }
    }

    override suspend fun update(
        filterId: String,
        draft: FilterDraft,
    ): Outcome<ContentFilter> {
        val body = draft.toLegacyJson(isUpdate = true) ?: return unsupported
        return api
            .putJson<LegacyFilterEntity>(path = pathOf(filterId), body = body)
            .map { it.body.toContentFilter() }
    }

    override suspend fun delete(filterId: String): Outcome<Unit> = api.delete<Unit>(path = pathOf(filterId)).map { }

    /** The path of the filter [filterId]. */
    private fun pathOf(filterId: String): String = "$LEGACY_FILTERS_PATH/${filterId.encodeURLPathPart()}"
}

/**
 * The v1 body for this draft, or null when the v1 API cannot hold it: not exactly one keyword, or no context
 * besides the account context, which the v1 API lacks.
 */
private fun FilterDraft.toLegacyJson(isUpdate: Boolean): JsonObject? {
    val keyword = keywords.singleOrNull() ?: return null
    val wireContexts = FilterContext.entries.filter { it in contexts && it != FilterContext.Account }
    if (wireContexts.isEmpty()) return null
    return buildJsonObject {
        put(key = "phrase", value = keyword.keyword)
        putJsonArray(key = "context") { wireContexts.forEach { add(JsonPrimitive(it.toWire())) } }
        put(key = "irreversible", value = action == FilterAction.Hide)
        put(key = "whole_word", value = keyword.isWholeWord)
        if (expiresInSeconds != null || isUpdate) put(key = "expires_in", value = expiresInSeconds)
    }
}
