package zone.thewired.droid.core.protocol.session

/**
 * One name and value pair of the signed-in account's profile, as the user typed it.
 */
public data class ProfileFieldEdit(
    /** The field's label. */
    val name: String,
    /** The field's value, as plain text. */
    val value: String,
)
