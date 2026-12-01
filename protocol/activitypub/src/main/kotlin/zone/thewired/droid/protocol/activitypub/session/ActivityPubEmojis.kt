package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.session.EmojiApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.EmojiEntity
import zone.thewired.droid.protocol.activitypub.mapping.toCustomEmoji

/** The path of the server's custom emoji list. */
private const val CUSTOM_EMOJIS_PATH = "/api/v1/custom_emojis"

/** The server's custom emoji through the Mastodon client API. */
internal class ActivityPubEmojis(
    /** The client every call goes through. */
    private val api: ApiClient,
) : EmojiApi {
    override suspend fun customEmojis(): Outcome<List<CustomEmoji>> =
        api
            .get<List<EmojiEntity>>(path = CUSTOM_EMOJIS_PATH)
            .map { response -> response.body.map { it.toCustomEmoji() } }
}
