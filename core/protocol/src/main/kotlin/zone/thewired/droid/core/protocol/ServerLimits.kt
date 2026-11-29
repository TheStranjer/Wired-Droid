package zone.thewired.droid.core.protocol

/** The limits a server puts on what the composer may send. */
public data class ServerLimits(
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
) {
    /** The values a server that publishes nothing gets. */
    public companion object {
        /** What a server that publishes nothing gets: the classic defaults most servers use. */
        public val DEFAULT: ServerLimits =
            ServerLimits(
                maxCharacters = 500,
                maxMediaAttachments = 4,
                maxPollOptions = 4,
                maxPollOptionCharacters = 50,
                minPollExpirationSeconds = 300,
                maxPollExpirationSeconds = 2_629_746,
            )
    }
}
