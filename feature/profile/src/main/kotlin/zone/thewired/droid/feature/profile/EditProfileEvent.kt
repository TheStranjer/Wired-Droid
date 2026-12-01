package zone.thewired.droid.feature.profile

/** Something the edit-profile view model asks the screen to do once. */
public sealed interface EditProfileEvent {
    /** The profile was saved; leave the screen. */
    public data object Saved : EditProfileEvent
}
