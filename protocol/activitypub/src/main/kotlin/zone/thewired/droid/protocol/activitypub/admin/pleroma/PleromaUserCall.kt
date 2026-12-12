package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.HttpMethod
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * One request of the users admin: its method, its path under [USERS_PATH], and whether the body names one account
 * by `nickname` instead of a `nicknames` list.
 */
internal data class PleromaUserCall(
    /** How the request is sent. */
    val method: HttpMethod,
    /** Where it goes, after [USERS_PATH]; empty for the accounts themselves. */
    val path: String,
    /** Whether the body names the account by `nickname` instead of a `nicknames` list. */
    val isSingleNickname: Boolean = false,
)

/** The body of this call for the account [nickname]. */
internal fun PleromaUserCall.body(nickname: String): JsonObject =
    if (isSingleNickname) {
        JsonObject(mapOf("nickname" to JsonPrimitive(nickname)))
    } else {
        JsonObject(mapOf("nicknames" to jsonListOf(nickname)))
    }

/** A JSON list holding only [value]. */
internal fun jsonListOf(value: String): JsonArray = JsonArray(listOf(JsonPrimitive(value)))
