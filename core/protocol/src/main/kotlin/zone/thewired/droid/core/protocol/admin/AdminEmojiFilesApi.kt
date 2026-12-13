package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** The calls on single emoji, other servers' packs and imports, for admins; part of [AdminEmojiPacksApi]. */
public interface AdminEmojiFilesApi {
    /** Adds the image [file] to the pack [pack] as the emoji [shortcode]. */
    public suspend fun addEmoji(
        pack: String,
        shortcode: String,
        file: MediaUpload,
    ): Outcome<Unit>

    /** Renames the emoji [emoji] of the pack [pack] to [newShortcode], keeping its file. */
    public suspend fun renameEmoji(
        pack: String,
        emoji: AdminPackEmoji,
        newShortcode: String,
    ): Outcome<Unit>

    /** Deletes the emoji [shortcode] from the pack [pack]. */
    public suspend fun deleteEmoji(
        pack: String,
        shortcode: String,
    ): Outcome<Unit>

    /** One page, from [cursor], of the packs the server [server] (a host name or address) shares. */
    public suspend fun remotePacks(
        server: String,
        cursor: Cursor?,
    ): Outcome<Page<AdminEmojiPack>>

    /** Downloads the pack [name] of the server [server] into this server as [saveAs] (blank keeps [name]). */
    public suspend fun download(
        server: String,
        name: String,
        saveAs: String,
    ): Outcome<Unit>

    /** Registers the packs on the server's disk that it does not know yet; answers their names. */
    public suspend fun importFromDisk(): Outcome<List<String>>

    /** Installs the zip [archive] as a new pack called [name]. */
    public suspend fun uploadArchive(
        name: String,
        archive: MediaUpload,
    ): Outcome<Unit>
}
