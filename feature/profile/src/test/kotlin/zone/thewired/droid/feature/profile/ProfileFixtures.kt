package zone.thewired.droid.feature.profile

import kotlinx.coroutines.CompletableDeferred
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.ProfileField
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.testing.SampleData
import kotlin.time.Instant

/** Profiles, relationships, posts, times and the image reader for the profile tests. */
internal object ProfileFixtures {
    /** The moment the screens are drawn at, a day after the sample posts were written. */
    val now: Instant = Instant.fromEpochSeconds(1_700_086_400L)

    /** The moment a field was verified. */
    val verifiedAt: Instant = Instant.fromEpochSeconds(1_700_000_000L)

    /** The account with the server id [id], without an avatar, with the display name [displayName]. */
    fun author(
        id: String = "7",
        displayName: String = "Lain",
        isBot: Boolean = false,
        isLocked: Boolean = false,
        emojis: List<CustomEmoji> = emptyList(),
    ): Author =
        Author(
            id = id,
            handle = Handle(user = "lain", host = "example.com"),
            displayName = displayName,
            avatarUrl = null,
            emojis = emojis,
            isBot = isBot,
            isLocked = isLocked,
        )

    /** The profile of [author] with the bio [note], without a header image. */
    fun profile(
        author: Author = author(),
        note: String = "<p>Present day, present time</p>",
        fields: List<ProfileField> = emptyList(),
    ): Profile =
        Profile(
            author = author,
            note = note,
            headerUrl = null,
            url = null,
            fields = fields,
            followersCount = 30,
            followingCount = 20,
            postsCount = 10,
            createdAt = null,
        )

    /** A field with the HTML [value]; verified when [isVerified]. */
    fun field(
        name: String = "web",
        value: String = "<p>example.com</p>",
        isVerified: Boolean = false,
    ): ProfileField = ProfileField(name = name, value = value, verifiedAt = if (isVerified) verifiedAt else null)

    /** How the signed-in account relates to the account [accountId]; by default not at all. */
    fun relationship(
        accountId: String = "7",
        isFollowing: Boolean = false,
        isFollowedBy: Boolean = false,
        isRequested: Boolean = false,
    ): Relationship =
        Relationship(
            accountId = accountId,
            isFollowing = isFollowing,
            isFollowedBy = isFollowedBy,
            isRequested = isRequested,
            isBlocking = false,
            isMuting = false,
        )

    /** A plain post with the server id [id], by the account [author], without media or poll. */
    fun post(
        id: String = "1",
        author: Author = author(),
        content: String = "<p>Hello profile $id</p>",
    ): Post {
        val sample = SampleData.post(id)
        return sample.copy(
            author = author,
            content = content,
            emojis = emptyList(),
            spoilerText = "",
            isSensitive = false,
            media = emptyList(),
            poll = null,
            reactions = emptyList(),
        )
    }

    /**
     * A reader that serves a small PNG named after the end of each URI, except the URIs in [unreadable].
     * While [gate] is set, reading waits for it, so a test can act while a file is being read.
     */
    class FakeImageReader : ImageReader {
        /** The URIs that cannot be read. */
        val unreadable: MutableSet<String> = mutableSetOf()

        /** Every URI read so far, in order. */
        val reads: MutableList<String> = mutableListOf()

        /** When set, every read waits until it completes. */
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun read(uri: String): MediaUpload? {
            reads += uri
            gate?.await()
            return if (uri in unreadable) null else upload(uri)
        }

        companion object {
            /** The upload this reader makes of the file at [uri]. */
            fun upload(uri: String): MediaUpload =
                MediaUpload(
                    fileName = uri.substringAfterLast('/'),
                    mimeType = "image/png",
                    description = "",
                    bytes = byteArrayOf(1, 2, 3),
                )
        }
    }
}
