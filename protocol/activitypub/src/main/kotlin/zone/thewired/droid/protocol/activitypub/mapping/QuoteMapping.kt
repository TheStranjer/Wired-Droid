package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Quote
import zone.thewired.droid.protocol.activitypub.api.entity.QuoteEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity

/** What this status quotes: Mastodon's `quote` first, then the Pleroma block; null when it quotes nothing. */
internal fun StatusEntity.toQuote(localHost: String): Quote? {
    val pleromaQuote = pleroma?.quote
    return when {
        quote != null -> quote.toQuote(localHost)
        pleromaQuote != null -> Quote.Shown(pleromaQuote.toPostWithoutQuote(localHost))
        pleroma?.quoteId != null -> Quote.Hidden
        else -> null
    }
}

/** Maps Mastodon's quote block: the status when it came, otherwise what the [QuoteEntity.state] says. */
private fun QuoteEntity.toQuote(localHost: String): Quote =
    when {
        quotedStatus != null -> Quote.Shown(quotedStatus.toPostWithoutQuote(localHost))
        state == "pending" -> Quote.Pending
        state in REMOVED_STATES -> Quote.Removed
        else -> Quote.Hidden
    }

/** Maps this quoted status without its own quote, so a chain of quotes stops after one level. */
private fun StatusEntity.toPostWithoutQuote(localHost: String): Post = toPost(localHost).copy(quote = null)

/** The quote states that mean the quote is gone. */
private val REMOVED_STATES: Set<String> = setOf("rejected", "revoked", "deleted")
