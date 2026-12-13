package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.admin.AdminEmojiPacksApi
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** An [AdminEmojiPacksApi] whose answers a test sets and whose calls it can read back. */
public class FakeAdminEmojiPacksApi : AdminEmojiPacksApi {
    /** Every call so far, e.g. `delete blobs`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [packs]. */
    public var packs: suspend (Cursor?) -> Outcome<Page<AdminEmojiPack>> = { UNSUPPORTED }

    /** The answer to [pack]. */
    public var pack: suspend (String) -> Outcome<AdminEmojiPack> = { UNSUPPORTED }

    /** The answer to [emoji]. */
    public var emoji: suspend (String, Cursor?) -> Outcome<Page<AdminPackEmoji>> = { _, _ -> UNSUPPORTED }

    /** The answer to [create]. */
    public var create: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    /** The answer to [updateMetadata]. */
    public var updateMetadata: suspend (String, AdminEmojiPackMetadata) -> Outcome<AdminEmojiPackMetadata> =
        { _, _ -> UNSUPPORTED }

    /** The answer to [delete]. */
    public var delete: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    /** The answer to [reload]. */
    public var reload: suspend () -> Outcome<Unit> = { UNSUPPORTED }

    override suspend fun packs(cursor: Cursor?): Outcome<Page<AdminEmojiPack>> {
        calls += "packs ${cursor?.value ?: "null"}"
        return packs.invoke(cursor)
    }

    override suspend fun pack(name: String): Outcome<AdminEmojiPack> {
        calls += "pack $name"
        return pack.invoke(name)
    }

    override suspend fun emoji(
        name: String,
        cursor: Cursor?,
    ): Outcome<Page<AdminPackEmoji>> {
        calls += "emoji $name ${cursor?.value ?: "null"}"
        return emoji.invoke(name, cursor)
    }

    override suspend fun create(name: String): Outcome<Unit> {
        calls += "create $name"
        return create.invoke(name)
    }

    override suspend fun updateMetadata(
        name: String,
        metadata: AdminEmojiPackMetadata,
    ): Outcome<AdminEmojiPackMetadata> {
        calls += "updateMetadata $name"
        return updateMetadata.invoke(name, metadata)
    }

    override suspend fun delete(name: String): Outcome<Unit> {
        calls += "delete $name"
        return delete.invoke(name)
    }

    override suspend fun reload(): Outcome<Unit> {
        calls += "reload"
        return reload.invoke()
    }
}
