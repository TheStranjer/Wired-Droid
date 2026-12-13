package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.admin.AdminEmojiFilesApi
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** The [AdminEmojiFilesApi] half of [FakeAdminEmojiPacksApi]: answers a test sets, calls it can read back. */
public open class FakeAdminEmojiFilesApi : AdminEmojiFilesApi {
    /** Every call so far, e.g. `delete blobs`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [addEmoji]. */
    public var addEmoji: suspend (String, String, MediaUpload) -> Outcome<Unit> = { _, _, _ -> UNSUPPORTED }

    /** The answer to [renameEmoji]. */
    public var renameEmoji: suspend (String, AdminPackEmoji, String) -> Outcome<Unit> = { _, _, _ -> UNSUPPORTED }

    /** The answer to [deleteEmoji]. */
    public var deleteEmoji: suspend (String, String) -> Outcome<Unit> = { _, _ -> UNSUPPORTED }

    /** The answer to [remotePacks]. */
    public var remotePacks: suspend (String, Cursor?) -> Outcome<Page<AdminEmojiPack>> = { _, _ -> UNSUPPORTED }

    /** The answer to [download]. */
    public var download: suspend (String, String, String) -> Outcome<Unit> = { _, _, _ -> UNSUPPORTED }

    /** The answer to [importFromDisk]. */
    public var importFromDisk: suspend () -> Outcome<List<String>> = { UNSUPPORTED }

    /** The answer to [uploadArchive]. */
    public var uploadArchive: suspend (String, MediaUpload) -> Outcome<Unit> = { _, _ -> UNSUPPORTED }

    override suspend fun addEmoji(
        pack: String,
        shortcode: String,
        file: MediaUpload,
    ): Outcome<Unit> {
        calls += "addEmoji $pack $shortcode ${file.fileName}"
        return addEmoji.invoke(pack, shortcode, file)
    }

    override suspend fun renameEmoji(
        pack: String,
        emoji: AdminPackEmoji,
        newShortcode: String,
    ): Outcome<Unit> {
        calls += "renameEmoji $pack ${emoji.shortcode} $newShortcode"
        return renameEmoji.invoke(pack, emoji, newShortcode)
    }

    override suspend fun deleteEmoji(
        pack: String,
        shortcode: String,
    ): Outcome<Unit> {
        calls += "deleteEmoji $pack $shortcode"
        return deleteEmoji.invoke(pack, shortcode)
    }

    override suspend fun remotePacks(
        server: String,
        cursor: Cursor?,
    ): Outcome<Page<AdminEmojiPack>> {
        calls += "remotePacks $server ${cursor?.value ?: "null"}"
        return remotePacks.invoke(server, cursor)
    }

    override suspend fun download(
        server: String,
        name: String,
        saveAs: String,
    ): Outcome<Unit> {
        calls += "download $server $name $saveAs"
        return download.invoke(server, name, saveAs)
    }

    override suspend fun importFromDisk(): Outcome<List<String>> {
        calls += "importFromDisk"
        return importFromDisk.invoke()
    }

    override suspend fun uploadArchive(
        name: String,
        archive: MediaUpload,
    ): Outcome<Unit> {
        calls += "uploadArchive $name ${archive.fileName}"
        return uploadArchive.invoke(name, archive)
    }
}
