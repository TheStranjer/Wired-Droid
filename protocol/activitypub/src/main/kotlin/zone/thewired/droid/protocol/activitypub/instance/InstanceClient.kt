package zone.thewired.droid.protocol.activitypub.instance

import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.isSuccess
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.InstanceV1Entity
import zone.thewired.droid.protocol.activitypub.api.entity.InstanceV2Entity

/** Reads a server's limits from its instance documents: v2 first, v1 as the fallback. */
internal class InstanceClient(
    private val http: HttpClient,
) {
    /** The limits [server] publishes; missing values, or all of them on failure, come from the defaults. */
    suspend fun limits(server: ServerAddress): ServerLimits {
        val v2 = fetch<InstanceV2Entity>("${server.origin}$V2_PATH")
        val configuration =
            if (v2 != null) {
                v2.configuration
            } else {
                fetch<InstanceV1Entity>("${server.origin}$V1_PATH")?.toConfiguration()
            }
        return configuration.toLimits()
    }

    /** The document at [url], or null when the server is unreachable, answers non-2xx or sends junk. */
    private suspend inline fun <reified T> fetch(url: String): T? =
        try {
            val response = http.get(url) { accept(ContentType.Application.Json) }
            if (response.status.isSuccess()) ApiJson.decodeFromString<T>(response.bodyAsText()) else null
        } catch (ignored: IOException) {
            null
        } catch (ignored: SerializationException) {
            null
        }

    private companion object {
        const val V2_PATH = "/api/v2/instance"
        const val V1_PATH = "/api/v1/instance"
    }
}
