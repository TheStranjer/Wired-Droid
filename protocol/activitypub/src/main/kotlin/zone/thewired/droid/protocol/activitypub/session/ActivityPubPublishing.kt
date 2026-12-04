package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.request.forms.formData
import io.ktor.http.content.PartData
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.PublishingApi
import zone.thewired.droid.core.protocol.session.ScheduledPost
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.MediaEntity
import zone.thewired.droid.protocol.activitypub.api.entity.PollEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ScheduledStatusEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.api.unreadableAnswer
import zone.thewired.droid.protocol.activitypub.mapping.parseInstantOrNull
import zone.thewired.droid.protocol.activitypub.mapping.toMedia
import zone.thewired.droid.protocol.activitypub.mapping.toPoll
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import java.util.UUID
import kotlin.time.Instant

/** The path posts are created at. */
private const val STATUSES_PATH = "/api/v1/statuses"

/** The key that holds a post back until the time it names. */
private const val SCHEDULED_AT = "scheduled_at"

/** The path of the current media upload endpoint. */
private const val MEDIA_PATH = "/api/v2/media"

/** The path of the older media endpoint: uploads without the current one, and reading and changing an upload. */
private const val LEGACY_MEDIA_PATH = "/api/v1/media"

/** The header that makes a repeated post request create the post only once. */
private const val IDEMPOTENCY_HEADER = "Idempotency-Key"

/** The status an unreadable upload answer is reported with; uploads answer 200 or 202. */
private const val UPLOAD_STATUS = 200

/** The content type that asks the server to format the text as Markdown. */
private const val MARKDOWN_CONTENT_TYPE = "text/markdown"

/**
 * A handle typed into a post's text, `@user` or `@user@host`, at the start or after whitespace and without
 * trailing punctuation; group 1 is the handle without its leading `@`.
 */
private val TYPED_MENTION = Regex("""(?:^|\s)@(\w(?:[\w.-]*\w)?(?:@[\w-]+(?:\.[\w-]+)+)?)""")

/** Writing posts, uploading media and voting through the Mastodon client API. */
internal class ActivityPubPublishing(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
    /** What the account's server can do; decides whether a local-only post may be sent. */
    val capabilities: Capabilities,
) : PublishingApi {
    override suspend fun publish(draft: PostDraft): Outcome<Post> {
        refusalOf(draft)?.let { return Outcome.Failure(it) }
        return api
            .postJson<StatusEntity>(path = STATUSES_PATH, body = bodyOf(draft), headers = creationHeaders())
            .map { it.body.toPost(localHost = account.server.host) }
    }

    override suspend fun schedule(
        draft: PostDraft,
        at: Instant,
    ): Outcome<ScheduledPost> {
        refusalOf(draft)?.let { return Outcome.Failure(it) }
        val body = JsonObject(bodyOf(draft) + (SCHEDULED_AT to JsonPrimitive(at.toString())))
        return api
            .postJson<ScheduledStatusEntity>(path = STATUSES_PATH, body = body, headers = creationHeaders())
            .map { ScheduledPost(id = it.body.id, at = parseInstantOrNull(it.body.scheduledAt) ?: at) }
    }

    /** Why the server cannot take [draft], or null when it can. */
    private fun refusalOf(draft: PostDraft): SessionError? =
        when {
            draft.visibility == Visibility.LocalOnly && !capabilities.has(Capability.LocalOnlyPosts) -> {
                SessionError.Unsupported(capability = Capability.LocalOnlyPosts)
            }

            draft.quoteId != null && !capabilities.has(Capability.QuotePosting) -> {
                SessionError.Unsupported(capability = Capability.QuotePosting)
            }

            else -> {
                null
            }
        }

    /** The JSON body that creates [draft]. */
    private fun bodyOf(draft: PostDraft): JsonObject {
        val isMarkdownSent = draft.isMarkdown && capabilities.has(Capability.MarkdownPosts)
        val json = draft.toJson(quoteParameter = capabilities.quoteParameter(), isMarkdownSent = isMarkdownSent)
        return json.withRecipients(recipientsOf(draft))
    }

    /** The headers of a request that creates a post: a fresh idempotency key. */
    private fun creationHeaders(): Map<String, String> = mapOf(IDEMPOTENCY_HEADER to UUID.randomUUID().toString())

    /**
     * The `to` list of [draft] in the nickname form the server looks accounts up by (`user` on this server,
     * `user@host` elsewhere): the addressed accounts, then the handles typed into the text. Empty, so not
     * sent, when nothing is addressed or the server cannot address outside the text.
     */
    private fun recipientsOf(draft: PostDraft): List<String> {
        if (draft.addressed.isEmpty() || !capabilities.has(Capability.ExplicitAddressing)) return emptyList()
        val addressed = draft.addressed.map { it.toNickname(localHost = account.server.host) }
        val typed = TYPED_MENTION.findAll(draft.text).map { it.groupValues[1] }.toList()
        return (addressed + typed).distinct()
    }

    override suspend fun delete(postId: String): Outcome<Unit> =
        api.delete<Unit>(path = "$STATUSES_PATH/${postId.encodeURLPathPart()}").map { }

    override suspend fun upload(media: MediaUpload): Outcome<MediaAttachment> {
        val current = api.postMultipart(path = MEDIA_PATH, parts = media.toParts())
        val isMissing = current is Outcome.Failure && current.error == SessionError.NotFound
        val answer = if (isMissing) api.postMultipart(path = LEGACY_MEDIA_PATH, parts = media.toParts()) else current
        return when (answer) {
            is Outcome.Failure -> answer
            is Outcome.Success -> answer.value.body.toAttachment()
        }
    }

    override suspend fun media(mediaId: String): Outcome<MediaAttachment> =
        api.get<MediaEntity>(path = mediaPath(mediaId)).map { it.body.toMedia() }

    override suspend fun describeMedia(
        mediaId: String,
        description: String,
    ): Outcome<MediaAttachment> {
        val body = buildJsonObject { put(key = "description", value = description) }
        return api
            .putJson<MediaEntity>(path = mediaPath(mediaId), body = body)
            .map { it.body.toMedia() }
    }

    override suspend fun vote(
        pollId: String,
        choices: List<Int>,
    ): Outcome<Poll> {
        val form = mapOf("choices[]" to choices.map { it.toString() })
        val path = "/api/v1/polls/${pollId.encodeURLPathPart()}/votes"
        return api.post<PollEntity>(path = path, form = form).map { it.body.toPoll() }
    }
}

/** The path of the uploaded file [mediaId]. */
private fun mediaPath(mediaId: String): String = "$LEGACY_MEDIA_PATH/${mediaId.encodeURLPathPart()}"

/**
 * The name the server takes a quoted post's id under: Pleroma-dialect servers (which always have local-only
 * posts) use `quote_id`.
 */
private fun Capabilities.quoteParameter(): String =
    if (has(Capability.LocalOnlyPosts)) "quote_id" else "quoted_status_id"

/**
 * The JSON body that creates the post this draft describes, naming a quoted post's id [quoteParameter] and
 * marking the text as Markdown when [isMarkdownSent].
 */
private fun PostDraft.toJson(
    quoteParameter: String,
    isMarkdownSent: Boolean,
): JsonObject =
    buildJsonObject {
        put(key = "status", value = text)
        put(key = "visibility", value = visibility.toWire())
        if (isMarkdownSent) put(key = "content_type", value = MARKDOWN_CONTENT_TYPE)
        if (spoilerText.isNotBlank()) put(key = "spoiler_text", value = spoilerText)
        if (isSensitive) put(key = "sensitive", value = true)
        if (mediaIds.isNotEmpty()) {
            put(key = "media_ids", element = buildJsonArray { mediaIds.forEach { add(JsonPrimitive(it)) } })
        }
        replyToId?.let { put(key = "in_reply_to_id", value = it) }
        quoteId?.let { put(key = quoteParameter, value = it) }
        poll?.let { draft ->
            put(
                key = "poll",
                element =
                    buildJsonObject {
                        putJsonArray(key = "options") { draft.options.forEach { add(JsonPrimitive(it)) } }
                        put(key = "expires_in", value = draft.expiresInSeconds)
                        put(key = "multiple", value = draft.isMultipleChoice)
                    },
            )
        }
    }

/** This handle as the server's nickname for the account: `user` on [localHost], `user@host` anywhere else. */
private fun Handle.toNickname(localHost: String): String =
    if (host.equals(localHost, ignoreCase = true)) user else "$user@$host"

/** This body with a `to` list of [recipients], or unchanged when there are none. */
private fun JsonObject.withRecipients(recipients: List<String>): JsonObject =
    if (recipients.isEmpty()) this else JsonObject(this + ("to" to JsonArray(recipients.map { JsonPrimitive(it) })))

/** The name the Mastodon client API gives this visibility. */
private fun Visibility.toWire(): String =
    when (this) {
        Visibility.Public -> "public"
        Visibility.Unlisted -> "unlisted"
        Visibility.FollowersOnly -> "private"
        Visibility.Direct -> "direct"
        Visibility.LocalOnly -> "local"
    }

/** The multipart form that uploads this file: the `file` part and the `description` part. */
private fun MediaUpload.toParts(): List<PartData> =
    formData {
        appendFile(key = "file", upload = this@toParts)
        append(key = "description", value = description)
    }

/** The attachment the upload answer [element] describes, or a failure when it is not one. */
private fun JsonElement.toAttachment(): Outcome<MediaAttachment> =
    try {
        Outcome.Success(ApiJson.decodeFromJsonElement(MediaEntity.serializer(), this).toMedia())
    } catch (ignored: SerializationException) {
        Outcome.Failure(unreadableAnswer(status = UPLOAD_STATUS))
    }
