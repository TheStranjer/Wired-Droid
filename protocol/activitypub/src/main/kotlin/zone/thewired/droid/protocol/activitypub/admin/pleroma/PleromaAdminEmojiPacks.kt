package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlinx.serialization.json.JsonObject
import zone.thewired.droid.core.protocol.admin.AdminEmojiFilesApi
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.admin.AdminEmojiPacksApi
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.PLEROMA_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.decodeBody

/** Where the emoji API lives. */
internal const val EMOJI_ROOT = "/api/v1/pleroma/emoji"

/** One pack. */
private const val PACK_PATH = "$EMOJI_ROOT/pack"

/** The list of local packs. */
private const val PACKS_PATH = "$EMOJI_ROOT/packs"

/** Makes the server read its emoji again. */
private const val RELOAD_PATH = "$PLEROMA_ADMIN_ROOT/reload_emoji"

/** How many packs or emoji one page holds. */
internal const val EMOJI_PAGE_SIZE = 30

/** The Pleroma dialect's emoji packs, through [api]; [localHost] is the server, where the pack files are served. */
internal class PleromaAdminEmojiPacks(
    /** Calls the server. */
    private val api: ApiClient,
    /** The server's host, for the emoji's image addresses. */
    private val localHost: String,
) : AdminEmojiPacksApi,
    AdminEmojiFilesApi by PleromaAdminEmojiFiles(api = api) {
    override suspend fun packs(cursor: Cursor?): Outcome<Page<AdminEmojiPack>> {
        val page = pageNumber(cursor)
        return api.get<EmojiPacksEntity>(path = PACKS_PATH, query = pageQuery(page)).map { response ->
            Page(
                items = response.body.packs.map { (name, pack) -> pack.toPack(name) },
                next = nextPage(page = page, pageSize = EMOJI_PAGE_SIZE, total = response.body.count),
                previous = null,
            )
        }
    }

    override suspend fun pack(name: String): Outcome<AdminEmojiPack> =
        api
            .get<EmojiPackEntity>(path = PACK_PATH, query = pageQuery(page = 1) + ("name" to name))
            .map { it.body.toPack(name) }

    override suspend fun emoji(
        name: String,
        cursor: Cursor?,
    ): Outcome<Page<AdminPackEmoji>> {
        val page = pageNumber(cursor)
        val query = pageQuery(page) + ("name" to name)
        return api.get<EmojiPackEntity>(path = PACK_PATH, query = query).map { response ->
            Page(
                items = response.body.files.toEmoji(host = localHost, pack = name),
                next = nextPage(page = page, pageSize = EMOJI_PAGE_SIZE, total = response.body.filesCount),
                previous = null,
            )
        }
    }

    override suspend fun create(name: String): Outcome<Unit> =
        send(method = HttpMethod.Post, path = PACK_PATH, name = name)

    override suspend fun updateMetadata(
        name: String,
        metadata: AdminEmojiPackMetadata,
    ): Outcome<AdminEmojiPackMetadata> {
        val body = JsonObject(mapOf("metadata" to metadata.toJson()))
        val answer =
            api.execute(
                method = HttpMethod.Patch,
                path = PACK_PATH,
                decode = { decodeBody<EmojiPackMetadataEntity>(it) },
            ) {
                url.parameters.append(name = "name", value = name)
                setBody(TextContent(text = body.toString(), contentType = ContentType.Application.Json))
            }
        return answer.map { it.body.toMetadata() }
    }

    override suspend fun delete(name: String): Outcome<Unit> =
        send(method = HttpMethod.Delete, path = PACK_PATH, name = name)

    override suspend fun reload(): Outcome<Unit> = send(method = HttpMethod.Post, path = RELOAD_PATH, name = null)

    /** Sends a bodiless [method] to [path] with the pack [name] (when not null) as the `name` parameter. */
    private suspend fun send(
        method: HttpMethod,
        path: String,
        name: String?,
    ): Outcome<Unit> {
        val answer =
            api.execute(method = method, path = path, decode = { decodeBody<Unit>(it) }) {
                name?.let { url.parameters.append(name = "name", value = it) }
            }
        return answer.map { it.body }
    }

    /** The query of page [page]. */
    private fun pageQuery(page: Int): Map<String, String> =
        mapOf("page" to page.toString(), "page_size" to EMOJI_PAGE_SIZE.toString())
}
