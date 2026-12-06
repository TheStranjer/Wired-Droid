package zone.thewired.droid.core.designsystem.icon

import zone.thewired.droid.core.designsystem.R

/**
 * The app's own icons: hard-edged pixel glyphs on a 12-cell grid, one vector
 * drawable each, drawn white so the caller tints them from the theme.
 * Each entry is named for what it means, not for the shape it draws.
 */
public enum class Glyph(
    /** The vector drawable resource that draws the glyph. */
    public val drawable: Int,
) {
    /** Reply to a post: an arrow pointing back. */
    Reply(R.drawable.ic_reply),

    /** Boost a post: two arrows chasing each other round a square. */
    Boost(R.drawable.ic_boost),

    /** Quote a post: a pair of quotation marks. */
    Quote(R.drawable.ic_quote),

    /** Favourite a post: a star. */
    Favourite(R.drawable.ic_favourite),

    /** React to a post with an emoji: a face with a plus. */
    React(R.drawable.ic_react),

    /** Bookmark a post: a ribbon with a notch. */
    Bookmark(R.drawable.ic_bookmark),

    /** Open more actions: three dots. */
    More(R.drawable.ic_more),

    /** The home timeline tab: a house. */
    Home(R.drawable.ic_home),

    /** The notifications tab: a bell. */
    Notifications(R.drawable.ic_notifications),

    /** The search tab: a magnifying glass. */
    Search(R.drawable.ic_search),

    /** The direct messages tab: a speech bubble. */
    Messages(R.drawable.ic_messages),

    /** The signed-in account's own tab: a person. */
    Account(R.drawable.ic_account),

    /** Write a new post: a pencil. */
    Compose(R.drawable.ic_compose),

    /** Attach media: a framed picture. */
    Media(R.drawable.ic_media),

    /** Attach a poll: three bars. */
    Poll(R.drawable.ic_poll),

    /** Add a content warning: a warning triangle. */
    ContentWarning(R.drawable.ic_content_warning),

    /** Media shown as it is: an open eye. */
    MediaShown(R.drawable.ic_media_shown),

    /** Media marked sensitive and hidden: a crossed-out eye. */
    MediaHidden(R.drawable.ic_media_hidden),

    /** Pick an emoji: a face. */
    Emoji(R.drawable.ic_emoji),

    /** Send what was written: an arrow pointing forward. */
    Send(R.drawable.ic_send),

    /** Visible to everyone: a globe. */
    VisibilityPublic(R.drawable.ic_visibility_public),

    /** Public but kept off the public timelines: an open padlock. */
    VisibilityUnlisted(R.drawable.ic_visibility_unlisted),

    /** Visible to followers only: a closed padlock. */
    VisibilityPrivate(R.drawable.ic_visibility_private),

    /** Visible only to the people mentioned: an at sign. */
    VisibilityDirect(R.drawable.ic_visibility_direct),

    /** Close what is open: a cross. */
    Close(R.drawable.ic_close),

    /** Play media: a triangle pointing forward. */
    Play(R.drawable.ic_play),

    /** Write in Markdown: an M beside an arrow pointing down. */
    Markdown(R.drawable.ic_markdown),

    /** Post what is playing: a musical note. */
    Scrobble(R.drawable.ic_scrobble),

    /** Wait while something is sent or processed: an hourglass. */
    Hourglass(R.drawable.ic_hourglass),

    /** Go back to the previous screen: an arrow pointing back. */
    Back(R.drawable.ic_back),

    /** Pick the post's language: a speech bubble with a capital A inside. */
    Language(R.drawable.ic_language),

    /** Open saved drafts: a floppy disk. */
    Drafts(R.drawable.ic_drafts),

    /** This server's public timeline: a server tower. */
    LocalTimeline(R.drawable.ic_local_timeline),

    /** The whole known network's timeline: five linked nodes in a ring. */
    Fediverse(R.drawable.ic_fediverse),

    /** One of the reader's lists: three rows of bullet and line. */
    List(R.drawable.ic_list),

    /** Manage lists: shortened list rows with a pencil over them. */
    EditLists(R.drawable.ic_edit_lists),

    /** An account's posts: a page of text. */
    Posts(R.drawable.ic_posts),

    /** Pinned posts: a push pin. */
    Pin(R.drawable.ic_pin),

    /** Mention the account: an at sign. */
    Mention(R.drawable.ic_mention),

    /** Mute the account: a speaker with a cross beside it. */
    Mute(R.drawable.ic_mute),

    /** Open the page in the browser: a square with an arrow leaving its corner. */
    OpenInBrowser(R.drawable.ic_open_in_browser),

    /** Explain what something means: a question mark. */
    Help(R.drawable.ic_help),
}
