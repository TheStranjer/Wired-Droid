package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.protocol.session.FilterApi
import zone.thewired.droid.core.protocol.session.FilterDraft
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.FilterEntity
import zone.thewired.droid.protocol.activitypub.mapping.toContentFilter
import zone.thewired.droid.protocol.activitypub.mapping.toWire

/** The path of the v2 filter API. */
private const val FILTERS_PATH = "/api/v2/filters"

/** Content filters through the Mastodon v2 filter API, on servers that have [Capability.FilterGroups]. */
internal class ActivityPubFilters(
    /** The client every call goes through. */
    private val api: ApiClient,
    /** What the account's server can do. */
    private val capabilities: Capabilities,
) : FilterApi {
    /** The failure for a server without filter groups. */
    private val unsupported = Outcome.Failure(SessionError.Unsupported(capability = Capability.FilterGroups))

    override suspend fun filters(): Outcome<List<ContentFilter>> {
        if (!capabilities.has(Capability.FilterGroups)) return unsupported
        return api
            .get<List<FilterEntity>>(FILTERS_PATH)
            .map { response -> response.body.map { it.toContentFilter() } }
    }

    override suspend fun create(draft: FilterDraft): Outcome<ContentFilter> {
        if (!capabilities.has(Capability.FilterGroups)) return unsupported
        return api
            .postJson<FilterEntity>(path = FILTERS_PATH, body = draft.toJson(isUpdate = false))
            .map { it.body.toContentFilter() }
    }

    override suspend fun update(
        filterId: String,
        draft: FilterDraft,
    ): Outcome<ContentFilter> {
        if (!capabilities.has(Capability.FilterGroups)) return unsupported
        return api
            .putJson<FilterEntity>(path = pathOf(filterId), body = draft.toJson(isUpdate = true))
            .map { it.body.toContentFilter() }
    }

    override suspend fun delete(filterId: String): Outcome<Unit> {
        if (!capabilities.has(Capability.FilterGroups)) return unsupported
        return api.delete<Unit>(path = pathOf(filterId)).map { }
    }

    /** The path of the filter [filterId]. */
    private fun pathOf(filterId: String): String = "$FILTERS_PATH/${filterId.encodeURLPathPart()}"
}

/**
 * The JSON body that creates ([isUpdate] false) or replaces this filter: kept and new keywords, removed ones
 * marked `_destroy`, and the expiry, which an update sends as null to clear it.
 */
private fun FilterDraft.toJson(isUpdate: Boolean): JsonObject =
    buildJsonObject {
        put(key = "title", value = title)
        putJsonArray(key = "context") {
            FilterContext.entries.filter { it in contexts }.forEach { add(JsonPrimitive(it.toWire())) }
        }
        put(key = "filter_action", value = action.toWire())
        if (expiresInSeconds != null || isUpdate) put(key = "expires_in", value = expiresInSeconds)
        putJsonArray(key = "keywords_attributes") {
            keywords.forEach { keyword ->
                addJsonObject {
                    keyword.id?.let { put(key = "id", value = it) }
                    put(key = "keyword", value = keyword.keyword)
                    put(key = "whole_word", value = keyword.isWholeWord)
                }
            }
            removedKeywordIds.forEach { id ->
                addJsonObject {
                    put(key = "id", value = id)
                    put(key = "_destroy", value = true)
                }
            }
        }
    }
