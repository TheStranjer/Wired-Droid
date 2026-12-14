package zone.thewired.droid.core.data

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.signin.AdminAccess
import kotlin.time.Instant

/** A signed-in account as the app remembers it; its token is kept apart, in the token store. */
public data class StoredAccount(
    /** Identifies the account across protocols and servers. */
    val key: AccountKey,
    /** The account's handle, `@user@host`. */
    val handle: Handle,
    /** The name shown for the account. */
    val displayName: String,
    /** Where the account's avatar is, or null when it has none. */
    val avatarUrl: String?,
    /** What the account's server can do. */
    val capabilities: Capabilities,
    /** The limits the account's server puts on what the composer may send. */
    val limits: ServerLimits,
    /** When the server's capabilities and limits were last detected, or null when only sign-in detected them. */
    val serverCheckedAt: Instant? = null,
    /**
     * The versionCode of the app that last detected the server, or null when unknown (stored by an older app, or only
     * sign-in detected it).
     */
    val serverCheckedBy: Int? = null,
    /** Whether the account's token may use the server's admin API. */
    val adminAccess: AdminAccess = AdminAccess.Unknown,
)
