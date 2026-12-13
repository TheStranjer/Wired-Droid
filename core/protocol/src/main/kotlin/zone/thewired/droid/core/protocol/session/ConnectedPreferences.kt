package zone.thewired.droid.core.protocol.session

/** The reader's Connected preferences. */
public data class ConnectedPreferences(
    /** How far the reader opted in, or null when they have not chosen yet. */
    public val consent: ConnectedConsent?,
    /** Whether Connected keeps only posts in [languages] (and posts with no language). */
    public val isLanguageFilterOn: Boolean = true,
    /** Lowercase language codes Connected keeps when the filter is on. */
    public val languages: List<String> = emptyList(),
)
