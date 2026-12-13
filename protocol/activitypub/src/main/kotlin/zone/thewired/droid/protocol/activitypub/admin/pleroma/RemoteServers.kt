package zone.thewired.droid.protocol.activitypub.admin.pleroma

/** The address the emoji API takes for the server [server]: always `https://`, without a trailing slash. */
internal fun httpsAddress(server: String): String =
    "https://" +
        server
            .trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .trimEnd('/')
