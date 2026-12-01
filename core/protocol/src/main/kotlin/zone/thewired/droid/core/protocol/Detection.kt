package zone.thewired.droid.core.protocol

import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress

/** What one protocol adapter found when it probed a server. */
public sealed interface Detection {
    /** The protocol that probed. */
    public val protocol: ProtocolId

    /** The server speaks [protocol] well enough to sign in. */
    public data class Supported(
        override val protocol: ProtocolId,
        /**
         * The server to sign in to and talk to: the one probed, or the host it delegates to
         * when its discovery documents live elsewhere.
         */
        val server: ServerAddress,
        /** What the server reports running. */
        val software: ServerSoftware,
        /** What the server can do. */
        val capabilities: Capabilities,
        /** What the server limits: characters, attachments and poll shape. */
        val limits: ServerLimits,
    ) : Detection

    /** The server cannot be used with [protocol], for [reason]. */
    public data class Unsupported(
        override val protocol: ProtocolId,
        /** Why. */
        val reason: UnsupportedReason,
    ) : Detection
}

/** Why a server cannot be used with a protocol. */
public sealed interface UnsupportedReason {
    /** The server could not be reached, or answered something unreadable. */
    public data class Unreachable(
        /** A short technical description, for logs and the diagnostics screen. */
        val detail: String,
    ) : UnsupportedReason

    /** The server runs software this client does not support. */
    public data class UnknownSoftware(
        /** What the server reports running. */
        val software: ServerSoftware,
    ) : UnsupportedReason

    /** The server runs a supported software at a version older than the minimum. */
    public data class SoftwareTooOld(
        /** What the server reports running. */
        val software: ServerSoftware,
        /** The oldest supported version. */
        val minimumVersion: String,
    ) : UnsupportedReason
}
