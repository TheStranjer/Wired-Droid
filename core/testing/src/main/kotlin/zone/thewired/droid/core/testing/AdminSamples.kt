package zone.thewired.droid.core.testing

import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji

/** Sample admin data for tests of the admin screens. */
public object AdminSamples {
    /** A shared pack called [name] holding [emojiCount] emoji. */
    public fun emojiPack(
        name: String = "blobs",
        emojiCount: Int = 2,
    ): AdminEmojiPack =
        AdminEmojiPack(
            name = name,
            metadata =
                AdminEmojiPackMetadata(
                    description = "Blob emoji",
                    license = "Apache 2.0",
                    homepage = "https://blobs.example",
                    isShared = true,
                    isDownloadable = true,
                ),
            emojiCount = emojiCount,
        )

    /** The emoji [shortcode] of the pack "blobs" on example.social. */
    public fun packEmoji(shortcode: String = "blob"): AdminPackEmoji =
        AdminPackEmoji(
            shortcode = shortcode,
            fileName = "$shortcode.png",
            url = "https://example.social/emoji/blobs/$shortcode.png",
        )
}
