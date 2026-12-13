package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.protocol.admin.AdminFrontend
import zone.thewired.droid.core.protocol.admin.AdminFrontendsApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.PLEROMA_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** The frontends the server knows. */
private const val FRONTENDS_PATH = "$PLEROMA_ADMIN_ROOT/frontends"

/** Installs one. */
private const val INSTALL_PATH = "$FRONTENDS_PATH/install"

/** The server's database config. */
private const val CONFIG_PATH = "$PLEROMA_ADMIN_ROOT/config"

/** The Pleroma and Akkoma frontends, through [api]. */
internal class PleromaAdminFrontends(
    /** Calls the server. */
    private val api: ApiClient,
) : AdminFrontendsApi {
    override suspend fun frontends(): Outcome<List<AdminFrontend>> =
        api
            .get<List<FrontendEntity>>(path = FRONTENDS_PATH)
            .map { response -> response.body.map { it.toFrontend() } }

    override suspend fun install(
        name: String,
        ref: String?,
    ): Outcome<List<AdminFrontend>> {
        val fields = mapOf("name" to JsonPrimitive(name))
        val body = JsonObject(ref?.let { fields + ("ref" to JsonPrimitive(it)) } ?: fields)
        return api
            .postJson<List<FrontendEntity>>(path = INSTALL_PATH, body = body)
            .map { response -> response.body.map { it.toFrontend() } }
    }

    override suspend fun makePrimary(
        name: String,
        ref: String,
    ): Outcome<Unit> =
        api
            .postJson<Unit>(path = CONFIG_PATH, body = primaryConfig(name = name, ref = ref))
            .map { it.body }
}

/** This frontend in the neutral model. */
internal fun FrontendEntity.toFrontend(): AdminFrontend =
    AdminFrontend(name = name, ref = ref, repository = git, isInstalled = isInstalled, installedRefs = installedRefs)

/** The config change that makes [ref] of [name] the primary frontend. */
internal fun primaryConfig(
    name: String,
    ref: String,
): JsonObject {
    val primary = JsonObject(mapOf("name" to JsonPrimitive(name), "ref" to JsonPrimitive(ref)))
    val tuple = JsonObject(mapOf("tuple" to JsonArray(listOf(JsonPrimitive(":primary"), primary))))
    val config =
        JsonObject(
            mapOf(
                "group" to JsonPrimitive(":pleroma"),
                "key" to JsonPrimitive(":frontends"),
                "value" to JsonArray(listOf(tuple)),
            ),
        )
    return JsonObject(mapOf("configs" to JsonArray(listOf(config))))
}
