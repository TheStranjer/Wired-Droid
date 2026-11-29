package zone.thewired.droid.core.model

/**
 * The identifier of a wire protocol: a short lowercase token.
 *
 * Core code treats it as an opaque token: only a protocol module knows what its
 * own identifier means (decision 3), and core never compares against a literal.
 */
public data class ProtocolId(
    /** The identifier: lowercase letters, digits and dashes. */
    val value: String,
) {
    init {
        require(PATTERN.matches(value)) { "Protocol ids are lowercase letters, digits and dashes: '$value'" }
    }

    override fun toString(): String = value

    private companion object {
        val PATTERN = Regex("[a-z][a-z0-9-]*")
    }
}
