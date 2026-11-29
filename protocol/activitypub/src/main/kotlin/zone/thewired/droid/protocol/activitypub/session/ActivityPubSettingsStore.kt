package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.SettingsStoreApi
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.ApiJson

/** The path of the settings documents, which the app name is appended to. */
private const val SETTINGS_PATH = "/api/v1/pleroma/settings/"

/** The status of the failure for a document that is not a JSON object, as a server would answer it. */
private const val BAD_REQUEST = 400

/** Settings documents kept on the server, through the settings store of the Mastodon client API. */
internal class ActivityPubSettingsStore(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
    /** What the account's server can do; both calls need [Capability.SettingsStore]. */
    val capabilities: Capabilities,
) : SettingsStoreApi {
    override suspend fun read(app: String): Outcome<String?> {
        if (!capabilities.has(Capability.SettingsStore)) return unsupported()
        return api
            .get<JsonObject>(pathOf(app))
            .map { response -> response.body.takeIf { it.isNotEmpty() }?.toString() }
    }

    override suspend fun write(
        app: String,
        json: String,
    ): Outcome<Unit> {
        if (!capabilities.has(Capability.SettingsStore)) return unsupported()
        val document =
            try {
                ApiJson.decodeFromString(deserializer = JsonObject.serializer(), string = json)
            } catch (ignored: SerializationException) {
                return Outcome.Failure(SessionError.Server(status = BAD_REQUEST, message = "not a JSON object"))
            }
        return api.patchJson<JsonObject>(path = pathOf(app), body = document).map { }
    }

    /** The path of the document stored under [app]. */
    private fun pathOf(app: String): String = "$SETTINGS_PATH${app.encodeURLPathPart()}"

    /** The failure for a server without a settings store. */
    private fun unsupported(): Outcome.Failure =
        Outcome.Failure(SessionError.Unsupported(capability = Capability.SettingsStore))
}
