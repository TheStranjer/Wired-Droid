package zone.thewired.droid.core.data

import kotlinx.serialization.Serializable
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.signin.AdminAccess
import kotlin.time.Instant

/** The stored form of a [StoredAccount], which the core types cannot be serialized as directly. */
@Serializable
internal data class StoredAccountDto(
    /** The account key's `storageKey`. */
    val key: String,
    /** The handle, written `@user@host`. */
    val handle: String,
    /** The name shown for the account. */
    val displayName: String,
    /** Where the avatar is, or null. */
    val avatarUrl: String? = null,
    /** The names of the server's capabilities. */
    val capabilities: List<String> = emptyList(),
    /** The server's limits. */
    val limits: ServerLimitsDto,
    /** When the server was last detected, in epoch milliseconds, or null. */
    val serverCheckedAt: Long? = null,
    /** The versionCode of the app that last detected the server, or null. */
    val serverCheckedBy: Int? = null,
    /** The name of the account's [AdminAccess], or null when stored by an older app. */
    val adminAccess: String? = null,
)

/** The stored form of a [ServerLimits], field by field. */
@Serializable
internal data class ServerLimitsDto(
    /** The most characters a post may hold. */
    val maxCharacters: Int,
    /** The most media attachments a post may carry. */
    val maxMediaAttachments: Int,
    /** The most choices a poll may offer. */
    val maxPollOptions: Int,
    /** The most characters one poll choice may hold. */
    val maxPollOptionCharacters: Int,
    /** The shortest time a poll may stay open, in seconds. */
    val minPollExpirationSeconds: Int,
    /** The longest time a poll may stay open, in seconds. */
    val maxPollExpirationSeconds: Int,
)

/** This account in its stored form. */
internal fun StoredAccount.toDto(): StoredAccountDto =
    StoredAccountDto(
        key = key.storageKey,
        handle = handle.toString(),
        displayName = displayName,
        avatarUrl = avatarUrl,
        capabilities = capabilities.toNames(),
        limits = limits.toDto(),
        serverCheckedAt = serverCheckedAt?.toEpochMilliseconds(),
        serverCheckedBy = serverCheckedBy,
        adminAccess = adminAccess.name,
    )

/**
 * The account this stored form describes, or null when its key or handle cannot be read.
 * Capability names this version does not know are dropped, and admin access it does not know reads as unknown.
 */
internal fun StoredAccountDto.toAccount(): StoredAccount? {
    val accountKey = AccountKey.parse(key) ?: return null
    val accountHandle = Handle.parse(handle) ?: return null
    return StoredAccount(
        key = accountKey,
        handle = accountHandle,
        displayName = displayName,
        avatarUrl = avatarUrl,
        capabilities = capabilities.toCapabilities(),
        limits = limits.toLimits(),
        serverCheckedAt = serverCheckedAt?.let { Instant.fromEpochMilliseconds(it) },
        serverCheckedBy = serverCheckedBy,
        adminAccess = AdminAccess.entries.firstOrNull { it.name == adminAccess } ?: AdminAccess.Unknown,
    )
}

/** These limits in their stored form. */
internal fun ServerLimits.toDto(): ServerLimitsDto =
    ServerLimitsDto(
        maxCharacters = maxCharacters,
        maxMediaAttachments = maxMediaAttachments,
        maxPollOptions = maxPollOptions,
        maxPollOptionCharacters = maxPollOptionCharacters,
        minPollExpirationSeconds = minPollExpirationSeconds,
        maxPollExpirationSeconds = maxPollExpirationSeconds,
    )

/** The limits this stored form describes. */
internal fun ServerLimitsDto.toLimits(): ServerLimits =
    ServerLimits(
        maxCharacters = maxCharacters,
        maxMediaAttachments = maxMediaAttachments,
        maxPollOptions = maxPollOptions,
        maxPollOptionCharacters = maxPollOptionCharacters,
        minPollExpirationSeconds = minPollExpirationSeconds,
        maxPollExpirationSeconds = maxPollExpirationSeconds,
    )

/** The names of these capabilities' features, as they are stored. */
internal fun Capabilities.toNames(): List<String> = features.map { it.name }

/** The capabilities these stored names describe; names this version does not know are dropped. */
internal fun List<String>.toCapabilities(): Capabilities {
    val known = Capability.entries.associateBy { it.name }
    return Capabilities(mapNotNull { known[it] }.toSet())
}
