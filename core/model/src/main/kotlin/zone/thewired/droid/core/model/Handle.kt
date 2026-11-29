package zone.thewired.droid.core.model

/**
 * An account handle, `@user@host`.
 *
 * Shown with its leading `@`; parsed with or without it. The host is kept
 * lowercase, the user part as written.
 */
public data class Handle(
    /** The part before the second `@`. */
    val user: String,
    /** The server's host name, lowercase. */
    val host: String,
) {
    init {
        require(USER.matches(user)) { "Not a user name: '$user'" }
        require(ServerAddress.parse(host)?.host == host) { "Not a host name: '$host'" }
    }

    override fun toString(): String = "@$user@$host"

    /** Parsers for user input. */
    public companion object {
        private val USER = Regex("[A-Za-z0-9_.-]+")

        /** The handle written as [input] (`@user@host` or `user@host`), or null. */
        public fun parse(input: String): Handle? {
            val parts = input.trim().removePrefix("@").split('@')
            if (parts.size != 2) return null
            val (user, rawHost) = parts
            val host = rawHost.lowercase()
            val isValid = USER.matches(user) && ServerAddress.parse(host)?.host == host
            return if (isValid) Handle(user, host) else null
        }
    }
}
