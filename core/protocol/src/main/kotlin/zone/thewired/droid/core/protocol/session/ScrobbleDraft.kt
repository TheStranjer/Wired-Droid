package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Visibility

/** A listen the user is about to post. Blank optional fields are left out. */
public data class ScrobbleDraft(
    /** The title of what played; must not be blank. */
    val title: String,
    /** The artist; blank when unknown. */
    val artist: String = "",
    /** The album; blank when unknown. */
    val album: String = "",
    /** How long it plays, in milliseconds, or null when unknown. */
    val lengthMillis: Long? = null,
    /** A web address for what played; blank when there is none. */
    val externalLink: String = "",
    /** The name of the app it was played in; blank to send none. */
    val source: String = "",
    /** Who may see the listen. [Visibility.LocalOnly] is refused. */
    val visibility: Visibility = Visibility.Public,
)
