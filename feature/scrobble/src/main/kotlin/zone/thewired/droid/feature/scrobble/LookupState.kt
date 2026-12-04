package zone.thewired.droid.feature.scrobble

/** Where looking up the pasted link stands. */
public sealed interface LookupState {
    /** Nothing was looked up yet. */
    public data object Idle : LookupState

    /** The lookup is running. */
    public data object Looking : LookupState

    /** The fields were filled by the lookup [source]; [isArtistGuessed] when the artist is only a guess. */
    public data class Filled(
        /** The lookup that filled them, for logs. */
        val source: String,
        /** Whether the artist is a guess the reader should check. */
        val isArtistGuessed: Boolean,
    ) : LookupState

    /** No lookup knows this kind of link; the reader fills the form. */
    public data object Unknown : LookupState

    /** A lookup knew the link but could not read it. */
    public data object Failed : LookupState
}
