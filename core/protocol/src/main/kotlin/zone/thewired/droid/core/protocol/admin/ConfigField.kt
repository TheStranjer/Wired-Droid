package zone.thewired.droid.core.protocol.admin

/**
 * One setting of a server's config the app knows how to show. Each admin config tab adds an enum implementing this
 * (for example `InstanceConfigField`); the protocol module maps every field to where the server keeps it.
 */
public interface ConfigField {
    /** The shape of the field's value. */
    public val kind: ConfigKind
}
