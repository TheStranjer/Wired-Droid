package zone.thewired.droid.feature.settings.filters

/** What the filter editor asks its screen to do once. */
public sealed interface FilterEditorEvent {
    /** The filter was saved: close the editor. */
    public data object Saved : FilterEditorEvent
}
