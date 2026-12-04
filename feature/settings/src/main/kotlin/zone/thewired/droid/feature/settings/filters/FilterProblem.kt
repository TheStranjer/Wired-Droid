package zone.thewired.droid.feature.settings.filters

/** Why the editor cannot save yet. */
public enum class FilterProblem {
    /** The filter has no title (only where filters have titles). */
    NoTitle,

    /** No keyword has any text. */
    NoKeyword,

    /** The filter applies nowhere. */
    NoContext,
}
