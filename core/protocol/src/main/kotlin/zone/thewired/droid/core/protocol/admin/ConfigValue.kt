package zone.thewired.droid.core.protocol.admin

/** One value of a server's config, as a tree the app can read and edit without knowing the wire format. */
public sealed interface ConfigValue {
    /** A string; also an option name or an atom the dialect spells as text. */
    public data class Text(
        /** The string. */
        val text: String,
    ) : ConfigValue

    /** A whole number. */
    public data class Whole(
        /** The number. */
        val number: Long,
    ) : ConfigValue

    /** A number with a fraction. */
    public data class Decimal(
        /** The number. */
        val number: Double,
    ) : ConfigValue

    /** A switch. */
    public data class Flag(
        /** Whether the switch is on. */
        val isOn: Boolean,
    ) : ConfigValue

    /** A list whose entries the server reads one by one. */
    public data class Items(
        /** The entries, in order. */
        val items: List<ConfigValue>,
    ) : ConfigValue

    /** A fixed-size group of values read together, such as a domain and its reason or a rate's window and limit. */
    public data class Tuple(
        /** The group's members, in order. */
        val items: List<ConfigValue>,
    ) : ConfigValue

    /** Named settings in the server's order (a keyword list); keys are bare names such as `name`. */
    public data class Keyword(
        /** The settings by name. */
        val entries: Map<String, ConfigValue>,
    ) : ConfigValue

    /** A map the server keeps as a map, not as named settings; keys are kept verbatim. */
    public data class Dictionary(
        /** The map's values by key. */
        val entries: Map<String, ConfigValue>,
    ) : ConfigValue

    /** No value (the server's null). */
    public data object Empty : ConfigValue
}
