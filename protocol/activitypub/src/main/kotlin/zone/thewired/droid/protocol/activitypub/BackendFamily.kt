package zone.thewired.droid.protocol.activitypub

/**
 * The server software families this client supports (decision 6), and the
 * oldest version of each it accepts. This module is the only place in the app
 * that reads a server's software name; everything else sees capabilities.
 */
internal enum class BackendFamily(
    /** The oldest supported version. */
    val minimumVersion: SoftwareVersion,
    /** Whether the family speaks the Pleroma API dialect on top of the Mastodon API. */
    val isPleromaDialect: Boolean,
) {
    Wired(SoftwareVersion(major = 1, minor = 0, patch = 0), isPleromaDialect = true),
    Pleroma(SoftwareVersion(major = 2, minor = 6, patch = 0), isPleromaDialect = true),
    Akkoma(SoftwareVersion(major = 3, minor = 10, patch = 0), isPleromaDialect = true),
    Mastodon(SoftwareVersion(major = 4, minor = 2, patch = 0), isPleromaDialect = false),
    ;

    companion object {
        /** The family of the software NodeInfo names [name], or null when it is not supported. */
        fun identify(name: String): BackendFamily? =
            when (name.lowercase()) {
                "wired" -> Wired
                "pleroma" -> Pleroma
                "akkoma" -> Akkoma
                "mastodon", "hometown", "glitchsoc" -> Mastodon
                else -> null
            }
    }
}
