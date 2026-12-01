package zone.thewired.droid.core.protocol.session

/**
 * A change to the signed-in account's profile, ready to save.
 */
public data class ProfileEdit(
    /** The new display name. */
    val displayName: String,
    /** The new bio, as plain text. */
    val note: String,
    /** The new profile fields, exactly as they should be saved; a field with an empty name and value is cleared. */
    val fields: List<ProfileFieldEdit>,
    /** The new avatar image, or null to keep the current one. */
    val avatar: MediaUpload? = null,
    /** The new header image, or null to keep the current one. */
    val header: MediaUpload? = null,
)
