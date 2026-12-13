package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminEmojiFilesApi
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The single emoji and imports of a server family without an emoji admin API: every call is unsupported. */
internal object UnsupportedAdminEmojiFiles : AdminEmojiFilesApi {
    /** Unsupported: the server has no emoji admin API. */
    override suspend fun addEmoji(
        pack: String,
        shortcode: String,
        file: MediaUpload,
    ): Outcome<Unit> = UNSUPPORTED

    /** Unsupported: the server has no emoji admin API. */
    override suspend fun renameEmoji(
        pack: String,
        emoji: AdminPackEmoji,
        newShortcode: String,
    ): Outcome<Unit> = UNSUPPORTED

    /** Unsupported: the server has no emoji admin API. */
    override suspend fun deleteEmoji(
        pack: String,
        shortcode: String,
    ): Outcome<Unit> = UNSUPPORTED

    /** Unsupported: the server has no emoji admin API. */
    override suspend fun remotePacks(
        server: String,
        cursor: Cursor?,
    ): Outcome<Page<AdminEmojiPack>> = UNSUPPORTED

    /** Unsupported: the server has no emoji admin API. */
    override suspend fun download(
        server: String,
        name: String,
        saveAs: String,
    ): Outcome<Unit> = UNSUPPORTED

    /** Unsupported: the server has no emoji admin API. */
    override suspend fun importFromDisk(): Outcome<List<String>> = UNSUPPORTED

    /** Unsupported: the server has no emoji admin API. */
    override suspend fun uploadArchive(
        name: String,
        archive: MediaUpload,
    ): Outcome<Unit> = UNSUPPORTED
}
