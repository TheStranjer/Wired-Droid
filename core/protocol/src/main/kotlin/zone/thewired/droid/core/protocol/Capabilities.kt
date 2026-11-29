package zone.thewired.droid.core.protocol

/** What one account's server can do (decision 5). */
public data class Capabilities(
    /** The features the server has. */
    val features: Set<Capability>,
) {
    /** Constants. */
    public companion object {
        /** A server that can do nothing beyond the protocol's basics. */
        public val NONE: Capabilities = Capabilities(emptySet())
    }
}

/** Whether the server has [capability]. */
public fun Capabilities.has(capability: Capability): Boolean = capability in features

/**
 * These capabilities without [capability], for a feature the server
 * advertised but whose endpoint turned out to be missing.
 */
public fun Capabilities.without(capability: Capability): Capabilities = Capabilities(features - capability)
