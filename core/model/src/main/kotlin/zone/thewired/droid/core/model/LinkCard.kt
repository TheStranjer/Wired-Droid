package zone.thewired.droid.core.model

/** The preview of the page a post links to, as the server fetched it. */
public data class LinkCard(
    /** The address of the linked page; always `http://` or `https://`. */
    val url: String,
    /** The page's title; may be empty. */
    val title: String,
    /** The page's description, as plain text; may be empty. */
    val description: String,
    /** The preview image's address (`https://` only), or null when there is none. */
    val imageUrl: String?,
    /** The preview image's description, or null when there is none. */
    val imageDescription: String?,
    /** The name of the site, such as a newspaper's, or null when the server did not say. */
    val providerName: String?,
    /** What the card shows. */
    val kind: LinkCardKind,
)
