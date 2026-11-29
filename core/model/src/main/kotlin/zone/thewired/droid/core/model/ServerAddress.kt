package zone.thewired.droid.core.model

/**
 * The server a user signs in to, reached over HTTPS.
 *
 * Built from what a person types: `example.social`, `https://example.social/`
 * and `Example.Social:8443` all parse. The host is kept lowercase.
 */
public data class ServerAddress(
    /** The DNS name, lowercase, without scheme, port or path. */
    val host: String,
    /** The TCP port, or null for the HTTPS default. */
    val port: Int? = null,
) {
    init {
        require(HOST.matches(host)) { "Not a host name: '$host'" }
        require(port == null || port in PORTS) { "Not a TCP port: ${port ?: "none"}" }
    }

    /** The origin URL, `https://host[:port]`, with no trailing slash. */
    val origin: String
        get() = if (port == null) "https://$host" else "https://$host:$port"

    /** Parsers for user input. */
    public companion object {
        private val HOST = Regex("[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)*")
        private val PORTS = 1..65_535

        /** The address typed as [input], or null when it is not a usable HTTPS address. */
        public fun parse(input: String): ServerAddress? {
            val trimmed = input.trim().removeSuffix("/")
            if (trimmed.startsWith("http://")) return null
            val authority = trimmed.removePrefix("https://")
            if (authority.contains('/') || authority.contains('@')) return null
            val host = authority.substringBefore(':').lowercase()
            val portText = authority.substringAfter(':', missingDelimiterValue = "")
            val port = if (portText.isEmpty()) null else portText.toIntOrNull() ?: return null
            val isPortValid = port == null || port in PORTS
            if (!HOST.matches(host) || !isPortValid) return null
            return ServerAddress(host, port)
        }
    }
}
