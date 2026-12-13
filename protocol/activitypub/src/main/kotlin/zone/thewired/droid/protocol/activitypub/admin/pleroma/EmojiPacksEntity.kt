package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.Serializable

/** One page of a server's packs, as the emoji API lists them. */
@Serializable
internal data class EmojiPacksEntity(
    /** How many packs there are in all. */
    val count: Int = 0,
    /** The packs of this page, by name, in the server's order. */
    val packs: Map<String, EmojiPackEntity> = emptyMap(),
)
