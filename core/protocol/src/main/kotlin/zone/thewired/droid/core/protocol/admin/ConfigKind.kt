package zone.thewired.droid.core.protocol.admin

/** The shape of a config field's value, which decides the widget that edits it. */
public enum class ConfigKind {
    /** [ConfigValue.Flag]. */
    Flag,

    /** [ConfigValue.Whole]. */
    Whole,

    /** [ConfigValue.Decimal]; a [ConfigValue.Whole] is read as one too. */
    Decimal,

    /** One line of [ConfigValue.Text]. */
    Text,

    /** Several lines of [ConfigValue.Text]: a description, a message, an email body. */
    LongText,

    /** [ConfigValue.Text] that is a password or a key: masked until shown. */
    Secret,

    /** One of the setting's options, as [ConfigValue.Text] holding the option's name. */
    Choice,

    /** Any of the setting's options, as [ConfigValue.Items] of [ConfigValue.Text] option names. */
    Choices,

    /** [ConfigValue.Items] of [ConfigValue.Text]. */
    TextList,

    /**
     * Two texts read together: a [ConfigValue.Tuple] (or [ConfigValue.Items]) of two [ConfigValue.Text]s,
     * or one Text.
     */
    TextPair,

    /**
     * [ConfigValue.Items] whose entries are a Text or a pair of Texts (a domain and its reason, a pattern and
     * its replacement).
     */
    PairList,

    /**
     * A rate limit: a Tuple of window (ms) and request count, an Items of two such Tuples (signed out,
     * signed in), or Empty.
     */
    Rate,

    /** [ConfigValue.Keyword] or [ConfigValue.Dictionary] of Texts. */
    TextMap,
}
