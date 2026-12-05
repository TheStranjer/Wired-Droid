package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Visibility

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
    /** Who the owner's posts reach unless they pick otherwise, or null when the server does not say. */
    val defaultVisibility: Visibility? = null,
    /** The owner's usual post language as an ISO 639 code, or null when the server does not say. */
    val defaultLanguage: String? = null,
    /**
     * Whether the owner's media is marked sensitive unless they choose otherwise, or null when the server does not
     * say.
     */
    val isSensitiveByDefault: Boolean? = null,
)
