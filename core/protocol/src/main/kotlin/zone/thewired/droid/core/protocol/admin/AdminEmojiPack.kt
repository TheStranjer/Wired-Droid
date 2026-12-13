package zone.thewired.droid.core.protocol.admin

/** An emoji pack as admins see it. */
public data class AdminEmojiPack(
    /** The pack's name, which is also its folder on the server. */
    val name: String,
    /** What the pack says about itself. */
    val metadata: AdminEmojiPackMetadata,
    /** How many emoji the pack holds. */
    val emojiCount: Int,
)
