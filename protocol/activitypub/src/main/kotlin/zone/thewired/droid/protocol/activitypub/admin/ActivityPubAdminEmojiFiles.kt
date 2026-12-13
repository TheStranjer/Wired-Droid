package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminEmojiFilesApi
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** The session's single emoji and imports: every call goes to the family's admin API through [families]. */
internal class ActivityPubAdminEmojiFiles(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminEmojiFilesApi {
    override suspend fun addEmoji(
        pack: String,
        shortcode: String,
        file: MediaUpload,
    ): Outcome<Unit> = families.call { it.emojiPacks.addEmoji(pack = pack, shortcode = shortcode, file = file) }

    override suspend fun renameEmoji(
        pack: String,
        emoji: AdminPackEmoji,
        newShortcode: String,
    ): Outcome<Unit> =
        families.call { it.emojiPacks.renameEmoji(pack = pack, emoji = emoji, newShortcode = newShortcode) }

    override suspend fun deleteEmoji(
        pack: String,
        shortcode: String,
    ): Outcome<Unit> = families.call { it.emojiPacks.deleteEmoji(pack = pack, shortcode = shortcode) }

    override suspend fun remotePacks(
        server: String,
        cursor: Cursor?,
    ): Outcome<Page<AdminEmojiPack>> = families.call { it.emojiPacks.remotePacks(server = server, cursor = cursor) }

    override suspend fun download(
        server: String,
        name: String,
        saveAs: String,
    ): Outcome<Unit> = families.call { it.emojiPacks.download(server = server, name = name, saveAs = saveAs) }

    override suspend fun importFromDisk(): Outcome<List<String>> = families.call { it.emojiPacks.importFromDisk() }

    override suspend fun uploadArchive(
        name: String,
        archive: MediaUpload,
    ): Outcome<Unit> = families.call { it.emojiPacks.uploadArchive(name = name, archive = archive) }
}
