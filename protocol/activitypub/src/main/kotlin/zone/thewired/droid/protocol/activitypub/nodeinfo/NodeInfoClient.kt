package zone.thewired.droid.protocol.activitypub.nodeinfo

import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.URLParserException
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.isSuccess
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import zone.thewired.droid.core.model.ServerAddress

/** The outcome of reading a server's NodeInfo. */
internal sealed interface NodeInfoResult {
    /** The server published [document]. */
    data class Found(
        /** The newest 2.x document the server links. */
        val document: NodeInfoDocument,
        /** The server the 2.x document lives on. */
        val server: ServerAddress,
    ) : NodeInfoResult

    /** No usable document, for the reason in [detail]. */
    data class Failed(
        /** What went wrong, for logs. */
        val detail: String,
    ) : NodeInfoResult
}

/** Reads a server's NodeInfo: the discovery document, then the newest 2.x document it links. */
internal class NodeInfoClient(
    private val http: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Reads [server]'s NodeInfo. Network, HTTP and parse failures come back as [NodeInfoResult.Failed]. */
    suspend fun fetch(server: ServerAddress): NodeInfoResult =
        try {
            val links = json.decodeFromString<NodeInfoLinks>(getText("${server.origin}$DISCOVERY_PATH"))
            val href = links.newest2x
            if (href == null) {
                NodeInfoResult.Failed("no NodeInfo 2.x link at ${server.origin}")
            } else {
                NodeInfoResult.Found(
                    document = json.decodeFromString<NodeInfoDocument>(getText(href)),
                    server = serverOf(href, server),
                )
            }
        } catch (exception: URLParserException) {
            NodeInfoResult.Failed("bad NodeInfo link: ${exception.message.orEmpty()}")
        } catch (exception: IOException) {
            NodeInfoResult.Failed("network error: ${exception.message.orEmpty()}")
        } catch (exception: SerializationException) {
            NodeInfoResult.Failed("unreadable NodeInfo: ${exception.message.orEmpty()}")
        } catch (exception: HttpStatusException) {
            NodeInfoResult.Failed(exception.message)
        }

    /** The HTTPS server [href] lives on, or [fallback] when it isn't an HTTPS URL this app can talk to. */
    private fun serverOf(
        href: String,
        fallback: ServerAddress,
    ): ServerAddress {
        val url = Url(href)
        if (url.protocol != URLProtocol.HTTPS) return fallback
        val authority = if (url.port == URLProtocol.HTTPS.defaultPort) url.host else "${url.host}:${url.port}"
        return ServerAddress.parse(authority) ?: fallback
    }

    private suspend fun getText(url: String): String {
        val response = http.get(url) { accept(ContentType.Application.Json) }
        if (!response.status.isSuccess()) throw HttpStatusException("HTTP ${response.status.value} from $url")
        return response.bodyAsText()
    }

    /** A non-2xx answer. */
    private class HttpStatusException(
        override val message: String,
    ) : Exception(message)

    private companion object {
        const val DISCOVERY_PATH = "/.well-known/nodeinfo"
    }
}
