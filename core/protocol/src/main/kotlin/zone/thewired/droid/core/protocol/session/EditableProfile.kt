package zone.thewired.droid.core.protocol.session

/**
 * Your own profile as you typed it: the bio and field values as plain text.
 */
public data class EditableProfile(
    /** The display name. */
    val displayName: String,
    /** The bio, as plain text. */
    val note: String,
    /** The profile fields, with plain-text values. */
    val fields: List<ProfileFieldEdit>,
)
