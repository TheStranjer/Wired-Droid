package zone.thewired.droid.core.data

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ServerLimits

/** Shared sample values of this module's tests; the fakes live in their own files. */
internal object TestDoubles {
    /** An account on `example.social` with the server id [id] and distinctive capabilities and limits. */
    fun account(
        id: String = "1",
        protocol: String = "proto",
    ): StoredAccount =
        StoredAccount(
            key = AccountKey(ProtocolId(protocol), ServerAddress("example.social"), id),
            handle = Handle("user$id", "example.social"),
            displayName = "User $id",
            avatarUrl = "https://example.social/avatars/$id.png",
            capabilities = Capabilities(setOf(Capability.Polls, Capability.Editing)),
            limits =
                ServerLimits(
                    maxCharacters = 1_000,
                    maxMediaAttachments = 6,
                    maxPollOptions = 8,
                    maxPollOptionCharacters = 80,
                    minPollExpirationSeconds = 600,
                    maxPollExpirationSeconds = 604_800,
                ),
        )
}
