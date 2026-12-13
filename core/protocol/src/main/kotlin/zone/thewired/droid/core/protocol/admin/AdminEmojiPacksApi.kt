package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** The server's custom emoji packs, for admins. */
public interface AdminEmojiPacksApi : AdminEmojiFilesApi {
    /** One page of the server's own packs from [cursor] (null for the first page), ordered by name. */
    public suspend fun packs(cursor: Cursor?): Outcome<Page<AdminEmojiPack>>

    /** The pack called [name]. */
    public suspend fun pack(name: String): Outcome<AdminEmojiPack>

    /** One page of the emoji in the pack [name] from [cursor] (null for the first page), ordered by shortcode. */
    public suspend fun emoji(
        name: String,
        cursor: Cursor?,
    ): Outcome<Page<AdminPackEmoji>>

    /** Creates an empty pack called [name]. */
    public suspend fun create(name: String): Outcome<Unit>

    /** Replaces the metadata of the pack [name] with [metadata]; answers the metadata as the server keeps it. */
    public suspend fun updateMetadata(
        name: String,
        metadata: AdminEmojiPackMetadata,
    ): Outcome<AdminEmojiPackMetadata>

    /** Deletes the pack [name] with its files. */
    public suspend fun delete(name: String): Outcome<Unit>

    /** Makes the server read its emoji from disk again. */
    public suspend fun reload(): Outcome<Unit>
}
