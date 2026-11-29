package zone.thewired.droid.feature.settings

/** Something the settings screen's view model asks the screen to do once. */
public sealed interface SettingsEvent {
    /** Offer [text] to the apps the person can share it with. */
    public data class Share(
        /** The text to share. */
        val text: String,
    ) : SettingsEvent
}
