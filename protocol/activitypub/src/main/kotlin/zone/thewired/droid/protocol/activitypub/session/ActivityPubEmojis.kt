package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.EmojiApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.EmojiEntity
import zone.thewired.droid.protocol.activitypub.api.withCursor
import zone.thewired.droid.protocol.activitypub.mapping.toCustomEmoji

/** The path of the server's custom emoji list. */
private const val CUSTOM_EMOJIS_PATH = "/api/v1/custom_emojis"

/** The path of the server's list of remote custom emoji. */
private const val REMOTE_EMOJIS_PATH = "/api/v1/wired/remote_emojis"

/** How many remote emoji to ask for per page: the server's maximum. */
private const val REMOTE_PAGE_SIZE = "200"

/** The answer to asking a server that lists no remote emoji for them. */
private val NO_REMOTE_EMOJIS = Outcome.Failure(SessionError.Unsupported(capability = Capability.RemoteEmojis))

/** The server's custom emoji through the Mastodon client API. */
internal class ActivityPubEmojis(
    /** The client every call goes through. */
    private val api: ApiClient,
    /** What the account's server can do. */
    private val capabilities: Capabilities,
) : EmojiApi {
    override suspend fun customEmojis(): Outcome<List<CustomEmoji>> =
        api
            .get<List<EmojiEntity>>(path = CUSTOM_EMOJIS_PATH)
            .map { response -> response.body.map { it.toCustomEmoji() } }

    override suspend fun remoteEmojis(cursor: Cursor?): Outcome<Page<CustomEmoji>> {
        if (!capabilities.has(Capability.RemoteEmojis)) return NO_REMOTE_EMOJIS
        val query = mapOf("limit" to REMOTE_PAGE_SIZE).withCursor(cursor)
        return api
            .get<List<EmojiEntity>>(path = REMOTE_EMOJIS_PATH, query = query)
            .map { response ->
                Page(
                    items = response.body.map { it.toCustomEmoji() },
                    next = response.next,
                    previous = response.previous,
                )
            }
    }
}
