package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.model.LinkCard
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Quote
import zone.thewired.droid.core.richtext.RichTextParser

/**
 * The link card to show under this post: none when the post quotes another and the card points at the quoted
 * post, through its fallback link or its address.
 */
internal fun Post.shownCard(): LinkCard? {
    val card = card ?: return null
    if (quote == null) return card
    val quotedPost = (quote as? Quote.Shown)?.post
    val quotedUrl = quotedPost?.url
    val isQuotedPost = card.url in RichTextParser.quoteFallbackLinks(content) || card.url == quotedUrl
    return card.takeUnless { isQuotedPost }
}
