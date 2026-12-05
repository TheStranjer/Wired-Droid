package zone.thewired.droid.feature.settings

/** Something the settings screen's view model asks the screen to do once. */
public sealed interface SettingsEvent {
    /** Share the log [text] as the file [fileName]. */
    public data class ShareLogs(
        /** The log to share. */
        val text: String,
        /** The name of the shared file. */
        val fileName: String,
    ) : SettingsEvent

    /** Ask where to save the log, suggesting [fileName]. */
    public data class PickLogFile(
        /** The suggested name of the saved file. */
        val fileName: String,
    ) : SettingsEvent
}
