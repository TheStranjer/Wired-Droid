package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminEmojiFilesApi
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.admin.AdminEmojiPacksApi
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The emoji packs of a server family without an emoji admin API: every call is unsupported. */
internal object UnsupportedAdminEmojiPacks :
    AdminEmojiPacksApi,
    AdminEmojiFilesApi by UnsupportedAdminEmojiFiles {
    /** Unsupported: the server has no emoji admin API. */
    override suspend fun packs(cursor: Cursor?): Outcome<Page<AdminEmojiPack>> = UNSUPPORTED

    /** Unsupported: the server has no emoji admin API. */
    override suspend fun pack(name: String): Outcome<AdminEmojiPack> = UNSUPPORTED

    /** Unsupported: the server has no emoji admin API. */
    override suspend fun emoji(
        name: String,
        cursor: Cursor?,
    ): Outcome<Page<AdminPackEmoji>> = UNSUPPORTED

    /** Unsupported: the server has no emoji admin API. */
    override suspend fun create(name: String): Outcome<Unit> = UNSUPPORTED

    /** Unsupported: the server has no emoji admin API. */
    override suspend fun updateMetadata(
        name: String,
        metadata: AdminEmojiPackMetadata,
    ): Outcome<AdminEmojiPackMetadata> = UNSUPPORTED

    /** Unsupported: the server has no emoji admin API. */
    override suspend fun delete(name: String): Outcome<Unit> = UNSUPPORTED

    /** Unsupported: the server has no emoji admin API. */
    override suspend fun reload(): Outcome<Unit> = UNSUPPORTED
}
