package zone.thewired.droid.core.protocol.session

/**
 * The new version of a post. Its visibility, reply and quote can't change; a post with a poll can't be
 * edited through this, as leaving the poll out removes it.
 */
public data class PostEdit(
    /** The text, as the user typed it. */
    val text: String,
    /** The content warning text; empty when there is none. */
    val spoilerText: String = "",
    /** Whether the media should be hidden until the reader asks. */
    val isSensitive: Boolean = false,
    /** The ids of the post's media, attached before or uploaded for the edit, in order. */
    val mediaIds: List<String> = emptyList(),
    /** New descriptions for media already attached to the post, by media id. */
    val mediaDescriptions: Map<String, String> = emptyMap(),
    /** Whether [text] is Markdown for the server to format, where the server has `Capability.MarkdownPosts`. */
    val isMarkdown: Boolean = false,
)
