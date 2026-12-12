package zone.thewired.droid.core.testing

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.PollOption
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserDetail
import kotlin.time.Instant

/** Fully populated model values, so every test starts from the same realistic data. */
public object SampleData {
    private const val HOST = "example.com"
    private const val BASE_URL = "https://example.com"
    private const val CREATED_AT_SECONDS = 1_700_000_000L
    private const val EDITED_AT_SECONDS = 1_700_000_600L
    private const val EXPIRES_AT_SECONDS = 1_700_086_400L
    private const val SCROBBLE_LENGTH_MILLIS = 205_000L

    /** An author with the server id [id]; its handle is `@user<id>@example.com`. */
    public fun author(id: String = "1"): Author =
        Author(
            id = id,
            handle = Handle(user = "user$id", host = HOST),
            displayName = "User $id :blobcat:",
            avatarUrl = "$BASE_URL/avatars/$id.png",
            emojis = listOf(emoji()),
            isBot = false,
            isLocked = false,
        )

    /** A post with the server id [id] written by [author], with media, a poll, a reaction and no boost. */
    public fun post(
        id: String = "1",
        author: Author = author(),
    ): Post =
        Post(
            id = id,
            url = "$BASE_URL/posts/$id",
            author = author,
            createdAt = Instant.fromEpochSeconds(epochSeconds = CREATED_AT_SECONDS),
            editedAt = Instant.fromEpochSeconds(epochSeconds = EDITED_AT_SECONDS),
            content = "<p>Post $id #sample :blobcat:</p>",
            spoilerText = "Sample warning",
            isSensitive = true,
            visibility = Visibility.Public,
            media = listOf(media(id)),
            poll = poll(id),
            mentions = listOf(Handle(user = "friend", host = HOST)),
            tags = listOf("sample"),
            emojis = listOf(emoji()),
            replyToId = null,
            repliesCount = 1,
            boostsCount = 2,
            favouritesCount = 3,
            isFavourited = false,
            isBoosted = false,
            isBookmarked = false,
            reactions = listOf(Reaction(emoji = "🔥", url = null, count = 1, isMine = false)),
            boost = null,
        )

    /** A listen with the server id [id] of the track [title], posted by [author], with no album or link. */
    public fun scrobble(
        id: String = "s1",
        title: String = "Duvet",
    ): Scrobble =
        Scrobble(
            id = id,
            account = author(),
            title = title,
            artist = "bôa",
            album = null,
            lengthMillis = SCROBBLE_LENGTH_MILLIS,
            externalLink = null,
            createdAt = Instant.fromEpochSeconds(epochSeconds = CREATED_AT_SECONDS),
        )

    /** A local account as staff see it, with the server id [id]. */
    public fun adminUser(id: String = "2"): AdminUser =
        AdminUser(
            id = id,
            nickname = "user$id",
            author = author(id = id),
            email = "user$id@example.social",
            isLocal = true,
            isActive = true,
            isConfirmed = true,
            isApproved = true,
            isSuggested = false,
            isAdmin = false,
            isModerator = false,
            isSilenced = false,
            isLoginDisabled = false,
            isSensitized = false,
            policies = emptySet(),
            registrationReason = null,
            createdAt = Instant.fromEpochSeconds(epochSeconds = CREATED_AT_SECONDS),
        )

    /** [adminUser] [id] with the actions a deactivatable local account offers and every policy. */
    public fun adminUserDetail(id: String = "2"): AdminUserDetail =
        AdminUserDetail(
            user = adminUser(id = id),
            actions = listOf(AdminUserAction.Deactivate, AdminUserAction.GrantModerator, AdminUserAction.Delete),
            policies = AdminPolicy.entries,
        )

    /** An open report [id] against [adminUser] "9", filed by [adminUser] "2", about one post. */
    public fun adminReport(id: String = "1"): AdminReport =
        AdminReport(
            id = id,
            state = AdminReportState.Open,
            target = adminUser(id = "9"),
            reporter = adminUser(id = "2"),
            comment = "spam",
            createdAt = Instant.fromEpochSeconds(epochSeconds = CREATED_AT_SECONDS),
            posts = listOf(post(id = "50", author = author(id = "9"))),
            notes = emptyList(),
            assignee = null,
            isAssignable = true,
            hasNoteSupport = true,
        )

    /** The key of a signed-in account on `example.com`, with the user id `1`. */
    public fun accountKey(): AccountKey =
        AccountKey(
            protocol = ProtocolId(value = "sample"),
            server = ServerAddress(host = HOST),
            userId = "1",
        )

    private fun emoji(): CustomEmoji = CustomEmoji(shortcode = "blobcat", url = "$BASE_URL/emoji/blobcat.png")

    private fun media(id: String): MediaAttachment =
        MediaAttachment(
            id = "media-$id",
            type = MediaType.Image,
            url = "$BASE_URL/media/$id.png",
            previewUrl = "$BASE_URL/media/$id-small.png",
            description = "A sample picture",
            blurhash = "LEHV6nWB2yk8pyo0adR*.7kCMdnj",
            width = 640,
            height = 480,
        )

    private fun poll(id: String): Poll =
        Poll(
            id = "poll-$id",
            options = listOf(PollOption(title = "Yes", votesCount = 2), PollOption(title = "No", votesCount = 1)),
            expiresAt = Instant.fromEpochSeconds(epochSeconds = EXPIRES_AT_SECONDS),
            isExpired = false,
            isMultipleChoice = false,
            votesCount = 3,
            votersCount = 3,
            ownVotes = emptyList(),
            hasVoted = false,
        )
}
