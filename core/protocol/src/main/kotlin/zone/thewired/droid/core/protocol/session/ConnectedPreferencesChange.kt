package zone.thewired.droid.core.protocol.session

/** A change to the reader's Connected preferences; null leaves that preference as it is. */
public data class ConnectedPreferencesChange(
    /** The new choice of how far to opt in. */
    public val consent: ConnectedConsent? = null,
    /** Whether the language filter is to be on. */
    public val isLanguageFilterOn: Boolean? = null,
    /** The new list of languages the filter keeps. */
    public val languages: List<String>? = null,
)
