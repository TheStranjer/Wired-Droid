package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.request.forms.formData
import io.ktor.http.content.PartData
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.AccountPostsFilter
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.PostingDefaults
import zone.thewired.droid.core.protocol.session.ProfileApi
import zone.thewired.droid.core.protocol.session.ProfileEdit
import zone.thewired.droid.core.protocol.session.ProfileFieldEdit
import zone.thewired.droid.core.protocol.session.ReportApi
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.PAGE_SIZE
import zone.thewired.droid.protocol.activitypub.api.Response
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.RelationshipEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.api.pageQuery
import zone.thewired.droid.protocol.activitypub.api.unreadableAnswer
import zone.thewired.droid.protocol.activitypub.api.withCursor
import zone.thewired.droid.protocol.activitypub.mapping.toAuthor
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import zone.thewired.droid.protocol.activitypub.mapping.toProfile
import zone.thewired.droid.protocol.activitypub.mapping.toRelationship
import zone.thewired.droid.protocol.activitypub.mapping.toVisibility
import zone.thewired.droid.protocol.activitypub.mapping.toWire

/** The start of every path that concerns one account. */
private const val ACCOUNTS_PATH = "/api/v1/accounts"

/** The path that answers the signed-in account, with its plain-text source. */
private const val VERIFY_PATH = "/api/v1/accounts/verify_credentials"

/** The path that saves the signed-in account's profile. */
private const val UPDATE_PATH = "/api/v1/accounts/update_credentials"

/** The status an unreadable update answer is reported with; updates answer 200. */
private const val UPDATE_STATUS = 200

/** Profiles, following, muting, blocking and reporting through the Mastodon client API. */
internal class ActivityPubProfiles(
    /** The client every call goes through. */
    private val api: ApiClient,
    /** The account the calls are made for. */
    account: AccountKey,
) : ProfileApi,
    ReportApi by ActivityPubReports(api) {
    /** The host of the account's own server, which decides how handles are written. */
    private val localHost: String = account.server.host

    override suspend fun profile(accountId: String): Outcome<Profile> =
        api
            .get<AccountEntity>(path = "$ACCOUNTS_PATH/${accountId.encodeURLPathPart()}")
            .map { it.body.toProfile(localHost) }

    override suspend fun editableProfile(): Outcome<EditableProfile> =
        api.get<AccountEntity>(path = VERIFY_PATH).map { it.body.toEditableProfile() }

    override suspend fun updateProfile(edit: ProfileEdit): Outcome<Profile> =
        when (val answer = api.patchMultipart(path = UPDATE_PATH, parts = edit.toParts())) {
            is Outcome.Failure -> answer
            is Outcome.Success -> answer.value.body.toUpdatedProfile(localHost)
        }

    override suspend fun updatePostingDefaults(defaults: PostingDefaults): Outcome<Unit> =
        api.patchMultipart(path = UPDATE_PATH, parts = defaults.toParts()).map { }

    override suspend fun posts(
        accountId: String,
        cursor: Cursor?,
        filter: AccountPostsFilter,
    ): Outcome<Page<Post>> {
        val path = "$ACCOUNTS_PATH/${accountId.encodeURLPathPart()}/statuses"
        val query = (mapOf("limit" to PAGE_SIZE) + filter.query()).withCursor(cursor)
        return api.get<List<StatusEntity>>(path = path, query = query).map { it.toPage(localHost) }
    }

    override suspend fun followers(
        accountId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> =
        api.accountList(
            path = "$ACCOUNTS_PATH/${accountId.encodeURLPathPart()}/followers",
            cursor = cursor,
            localHost = localHost,
        )

    override suspend fun following(
        accountId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> =
        api.accountList(
            path = "$ACCOUNTS_PATH/${accountId.encodeURLPathPart()}/following",
            cursor = cursor,
            localHost = localHost,
        )

    override suspend fun relationship(accountId: String): Outcome<Relationship> =
        when (
            val answer =
                api.get<List<RelationshipEntity>>(
                    path = "$ACCOUNTS_PATH/relationships",
                    query =
                        mapOf("id[]" to accountId),
                )
        ) {
            is Outcome.Failure -> {
                answer
            }

            is Outcome.Success -> {
                answer.value.body
                    .firstOrNull()
                    ?.let { Outcome.Success(it.toRelationship()) }
                    ?: Outcome.Failure(SessionError.NotFound)
            }
        }

    override suspend fun setFollowing(
        accountId: String,
        follow: Boolean,
    ): Outcome<Relationship> = api.relate(accountId = accountId, action = if (follow) "follow" else "unfollow")

    override suspend fun setMuting(
        accountId: String,
        mute: Boolean,
    ): Outcome<Relationship> = api.relate(accountId = accountId, action = if (mute) "mute" else "unmute")

    override suspend fun setBlocking(
        accountId: String,
        block: Boolean,
    ): Outcome<Relationship> = api.relate(accountId = accountId, action = if (block) "block" else "unblock")
}

/** Posts the relationship [action] (`follow`, `mute`, `unblock`, ...) to the account [accountId]. */
private suspend fun ApiClient.relate(
    accountId: String,
    action: String,
): Outcome<Relationship> =
    post<RelationshipEntity>(path = "$ACCOUNTS_PATH/${accountId.encodeURLPathPart()}/$action")
        .map { it.body.toRelationship() }

/** One page of the account list at [path] (an account's followers or following), starting at [cursor]. */
private suspend fun ApiClient.accountList(
    path: String,
    cursor: Cursor?,
    localHost: String,
): Outcome<Page<Author>> =
    get<List<AccountEntity>>(path = path, query = pageQuery(cursor)).map { it.toAuthorPage(localHost) }

/** The account's profile as its owner typed it: plain-text bio and fields, empty when the server sent no source. */
private fun AccountEntity.toEditableProfile(): EditableProfile =
    EditableProfile(
        displayName = displayName,
        note = source?.note.orEmpty(),
        fields = source?.fields.orEmpty().map { ProfileFieldEdit(name = it.name, value = it.value) },
        defaultVisibility = source?.privacy?.takeIf { it.isNotBlank() }?.toVisibility(),
        defaultLanguage = source?.language?.takeIf { it.isNotBlank() },
        isSensitiveByDefault = source?.isSensitive,
    )

/** The form that saves these defaults in the account's source. */
private fun PostingDefaults.toParts(): List<PartData> =
    formData {
        append(key = "source[privacy]", value = visibility.toWire())
        append(key = "source[sensitive]", value = isSensitive.toString())
    }

/** The multipart form that saves this edit; the field slots count up from 0 and the images are sent only when given. */
private fun ProfileEdit.toParts(): List<PartData> =
    formData {
        append(key = "display_name", value = displayName)
        append(key = "note", value = note)
        fields.forEachIndexed { index, field ->
            append(key = "fields_attributes[$index][name]", value = field.name)
            append(key = "fields_attributes[$index][value]", value = field.value)
        }
        avatar?.let { appendFile(key = "avatar", upload = it) }
        header?.let { appendFile(key = "header", upload = it) }
    }

/** The profile the update answer [this] describes, or a failure when it is not an account. */
private fun JsonElement.toUpdatedProfile(localHost: String): Outcome<Profile> =
    try {
        Outcome.Success(ApiJson.decodeFromJsonElement(AccountEntity.serializer(), this).toProfile(localHost))
    } catch (ignored: SerializationException) {
        Outcome.Failure(unreadableAnswer(status = UPDATE_STATUS))
    }

/** The query parameters of this filter: the three are the shared filters of the account statuses endpoint. */
private fun AccountPostsFilter.query(): Map<String, String> =
    when (this) {
        AccountPostsFilter.Posts -> mapOf("exclude_replies" to "true")
        AccountPostsFilter.WithReplies -> emptyMap()
        AccountPostsFilter.Media -> mapOf("only_media" to "true")
        AccountPostsFilter.Pinned -> mapOf("pinned" to "true")
    }

/** This answer as a page of posts, with the paging cursors the server sent. */
private fun Response<List<StatusEntity>>.toPage(localHost: String): Page<Post> =
    Page(items = body.map { it.toPost(localHost) }, next = next, previous = previous)

/** This answer as a page of accounts, with the paging cursors the server sent. */
private fun Response<List<AccountEntity>>.toAuthorPage(localHost: String): Page<Author> =
    Page(items = body.map { it.toAuthor(localHost) }, next = next, previous = previous)
