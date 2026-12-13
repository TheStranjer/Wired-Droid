package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminEmojiFilesApi
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.admin.AdminEmojiPacksApi
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** The session's emoji packs: every call goes to the admin API of the server's family through [families]. */
internal class ActivityPubAdminEmojiPacks(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminEmojiPacksApi,
    AdminEmojiFilesApi by ActivityPubAdminEmojiFiles(families) {
    override suspend fun packs(cursor: Cursor?): Outcome<Page<AdminEmojiPack>> =
        families.call { it.emojiPacks.packs(cursor) }

    override suspend fun pack(name: String): Outcome<AdminEmojiPack> = families.call { it.emojiPacks.pack(name) }

    override suspend fun emoji(
        name: String,
        cursor: Cursor?,
    ): Outcome<Page<AdminPackEmoji>> = families.call { it.emojiPacks.emoji(name = name, cursor = cursor) }

    override suspend fun create(name: String): Outcome<Unit> = families.call { it.emojiPacks.create(name) }

    override suspend fun updateMetadata(
        name: String,
        metadata: AdminEmojiPackMetadata,
    ): Outcome<AdminEmojiPackMetadata> =
        families.call { it.emojiPacks.updateMetadata(name = name, metadata = metadata) }

    override suspend fun delete(name: String): Outcome<Unit> = families.call { it.emojiPacks.delete(name) }

    override suspend fun reload(): Outcome<Unit> = families.call { it.emojiPacks.reload() }
}
