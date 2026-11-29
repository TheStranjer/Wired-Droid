package zone.thewired.droid.core.model

/**
 * Identifies one signed-in account across protocols, servers and users.
 */
public data class AccountKey(
    /** The protocol the account speaks. */
    val protocol: ProtocolId,
    /** The server the account lives on. */
    val server: ServerAddress,
    /** The server's id for the account: non-blank, no whitespace. */
    val userId: String,
) {
    init {
        require(userId.isNotBlank()) { "The user id is blank" }
        require(userId.none { it.isWhitespace() }) { "The user id contains whitespace: '$userId'" }
    }

    /** The key as one string, `protocol origin userId`, for storage; [parse] reads it back. */
    val storageKey: String
        get() = "${protocol.value} ${server.origin} $userId"

    /** Parsers for stored keys. */
    public companion object {
        private const val PART_COUNT = 3

        /** The account key written by [storageKey] as [storageKey], or null when it is malformed. */
        public fun parse(storageKey: String): AccountKey? {
            val parts = storageKey.split(' ')
            if (parts.size != PART_COUNT) return null
            val server = ServerAddress.parse(parts[1]) ?: return null
            return try {
                AccountKey(ProtocolId(parts[0]), server, parts[2])
            } catch (ignored: IllegalArgumentException) {
                null
            }
        }
    }
}
