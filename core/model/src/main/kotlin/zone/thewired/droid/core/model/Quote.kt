package zone.thewired.droid.core.model

/** What a post quotes, as far as the reader may see it. */
public sealed interface Quote {
    /** The quoted post, shown inside the quoting one. */
    public data class Shown(
        /** The quoted post. */
        val post: Post,
    ) : Quote

    /** The quoted post's author hasn't approved the quote yet. */
    public data object Pending : Quote

    /** The quote was refused or withdrawn, or the quoted post was deleted. */
    public data object Removed : Quote

    /** The quoted post exists but the reader may not see it. */
    public data object Hidden : Quote
}
