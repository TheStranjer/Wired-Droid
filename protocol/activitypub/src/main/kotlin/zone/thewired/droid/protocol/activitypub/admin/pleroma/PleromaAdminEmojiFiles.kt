package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.protocol.admin.AdminEmojiFilesApi
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.decodeBody
import zone.thewired.droid.protocol.activitypub.session.appendFile

/** The emoji files of a pack. */
private const val FILES_PATH = "$EMOJI_ROOT/packs/files"

/** Another server's shared packs. */
private const val REMOTE_PATH = "$EMOJI_ROOT/packs/remote"

/** Downloads another server's pack. */
private const val DOWNLOAD_PATH = "$EMOJI_ROOT/packs/download"

/** Installs an uploaded zip. */
private const val ZIP_PATH = "$EMOJI_ROOT/packs/download_zip"

/** Registers the packs found on disk. */
private const val IMPORT_PATH = "$EMOJI_ROOT/packs/import"

/** The field that names an emoji. */
private const val SHORTCODE_FIELD = "shortcode"

/** The Pleroma dialect's calls on single emoji, remote packs and imports, through [api]. */
internal class PleromaAdminEmojiFiles(
    /** Calls the server. */
    private val api: ApiClient,
) : AdminEmojiFilesApi {
    override suspend fun addEmoji(
        pack: String,
        shortcode: String,
        file: MediaUpload,
    ): Outcome<Unit> {
        val form =
            formData {
                append(key = SHORTCODE_FIELD, value = shortcode)
                append(key = "filename", value = file.fileName)
                appendFile(key = "file", upload = file)
            }
        val answer =
            api.execute(method = HttpMethod.Post, path = FILES_PATH, decode = { decodeBody<Unit>(it) }) {
                url.parameters.append(name = "name", value = pack)
                setBody(MultiPartFormDataContent(form))
            }
        return answer.map { it.body }
    }

    override suspend fun renameEmoji(
        pack: String,
        emoji: AdminPackEmoji,
        newShortcode: String,
    ): Outcome<Unit> {
        val fields =
            mapOf(
                SHORTCODE_FIELD to JsonPrimitive(emoji.shortcode),
                "new_shortcode" to JsonPrimitive(newShortcode),
                "new_filename" to JsonPrimitive(emoji.fileName),
                "force" to JsonPrimitive(false),
            )
        return sendJson(
            method = HttpMethod.Patch,
            path = FILES_PATH,
            query = mapOf("name" to pack),
            body = JsonObject(fields),
        )
    }

    override suspend fun deleteEmoji(
        pack: String,
        shortcode: String,
    ): Outcome<Unit> =
        sendJson(
            method = HttpMethod.Delete,
            path = FILES_PATH,
            query = mapOf("name" to pack, SHORTCODE_FIELD to shortcode),
            body = null,
        )

    override suspend fun remotePacks(
        server: String,
        cursor: Cursor?,
    ): Outcome<Page<AdminEmojiPack>> {
        val page = pageNumber(cursor)
        val query =
            mapOf(
                "url" to httpsAddress(server),
                "page" to page.toString(),
                "page_size" to EMOJI_PAGE_SIZE.toString(),
            )
        return api.get<EmojiPacksEntity>(path = REMOTE_PATH, query = query).map { response ->
            Page(
                items = response.body.packs.map { (name, pack) -> pack.toPack(name) },
                next = nextPage(page = page, pageSize = EMOJI_PAGE_SIZE, total = response.body.count),
                previous = null,
            )
        }
    }

    override suspend fun download(
        server: String,
        name: String,
        saveAs: String,
    ): Outcome<Unit> {
        val fields = mapOf("url" to JsonPrimitive(httpsAddress(server)), "name" to JsonPrimitive(name))
        val target = saveAs.trim()
        val body = if (target.isEmpty() || target == name) fields else fields + ("as" to JsonPrimitive(target))
        return sendJson(method = HttpMethod.Post, path = DOWNLOAD_PATH, query = emptyMap(), body = JsonObject(body))
    }

    override suspend fun importFromDisk(): Outcome<List<String>> =
        api.get<List<String>>(path = IMPORT_PATH).map { it.body }

    override suspend fun uploadArchive(
        name: String,
        archive: MediaUpload,
    ): Outcome<Unit> {
        val form =
            formData {
                append(key = "name", value = name)
                appendFile(key = "file", upload = archive)
            }
        val answer =
            api.execute(method = HttpMethod.Post, path = ZIP_PATH, decode = { decodeBody<Unit>(it) }) {
                setBody(MultiPartFormDataContent(form))
            }
        return answer.map { it.body }
    }

    /** Sends [method] to [path] with the parameters [query] and the JSON [body] (none when null). */
    private suspend fun sendJson(
        method: HttpMethod,
        path: String,
        query: Map<String, String>,
        body: JsonObject?,
    ): Outcome<Unit> {
        val answer =
            api.execute(method = method, path = path, decode = { decodeBody<Unit>(it) }) {
                query.forEach { (key, value) -> url.parameters.append(name = key, value = value) }
                body?.let { setBody(TextContent(text = it.toString(), contentType = ContentType.Application.Json)) }
            }
        return answer.map { it.body }
    }
}
