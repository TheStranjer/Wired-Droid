package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Quote
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.PleromaStatusEntity
import zone.thewired.droid.protocol.activitypub.api.entity.QuoteEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class QuoteMappingTest {
    private val host = "example.social"

    private fun fixture(name: String): StatusEntity =
        ApiJson.decodeFromString<StatusEntity>(Fixtures.read("api/$name.json"))

    private fun status(
        id: String = "1",
        quote: QuoteEntity? = null,
        pleroma: PleromaStatusEntity? = null,
        reblog: StatusEntity? = null,
    ): StatusEntity =
        StatusEntity(
            id = id,
            createdAt = "2026-12-01T09:00:00.000Z",
            account = AccountEntity(id = "2", username = "u", acct = "u"),
            quote = quote,
            pleroma = pleroma,
            reblog = reblog,
        )

    private fun mastodon(
        state: String,
        quotedStatus: StatusEntity? = null,
        quotedStatusId: String? = null,
    ): StatusEntity =
        status(quote = QuoteEntity(state = state, quotedStatus = quotedStatus, quotedStatusId = quotedStatusId))

    private fun shownId(quote: Quote?): String = assertIs<Quote.Shown>(quote).post.id

    @Test
    fun `a Wired status with both shapes shows the quoted post`() {
        val post = fixture("quote-wired").toPost(host)
        assertEquals("01a2117b-e466-76df-9805-4d1aa663b8d6", post.id)
        assertEquals("01a2117b-cffe-73b9-af9b-67dee5fc5692", shownId(post.quote))
    }

    @Test
    fun `the Mastodon block wins over the Pleroma block`() {
        val both = fixture("quote-wired")
        val pleromaQuote = both.pleroma?.quote?.copy(id = "other")
        val changed = both.copy(pleroma = both.pleroma?.copy(quote = pleromaQuote))
        assertEquals("01a2117b-cffe-73b9-af9b-67dee5fc5692", shownId(changed.toPost(host).quote))
    }

    @Test
    fun `every family maps the same quote to the same shape`() {
        val wired = fixture("quote-wired").toPost(host).quote
        val mastodon = fixture("quote-mastodon").toPost(host).quote
        val pleroma = fixture("quote-pleroma").toPost(host).quote
        assertEquals("115000000000000002", shownId(mastodon))
        assertEquals("AbCdEf0002", shownId(pleroma))
        listOf(wired, mastodon, pleroma).forEach { quote ->
            val post = assertIs<Quote.Shown>(quote).post
            assertEquals("<p>The original.</p>", post.content)
            assertNull(post.quote)
        }
        val fromMastodon = fixture("quote-mastodon")
        val asPleroma =
            fromMastodon.copy(
                quote = null,
                pleroma = PleromaStatusEntity(quote = fromMastodon.quote?.quotedStatus),
            )
        assertEquals(fromMastodon.toPost(host).quote, asPleroma.toPost(host).quote)
    }

    @Test
    fun `a Mastodon accepted quote with its status is shown`() {
        assertEquals("7", shownId(mastodon("accepted", status(id = "7")).toPost(host).quote))
    }

    @Test
    fun `a pending quote is pending`() {
        assertEquals(Quote.Pending, mastodon("pending").toPost(host).quote)
    }

    @Test
    fun `rejected, revoked and deleted quotes are removed`() {
        listOf("rejected", "revoked", "deleted").forEach { state ->
            assertEquals(Quote.Removed, mastodon(state).toPost(host).quote, state)
        }
    }

    @Test
    fun `unauthorized, unknown and statusless accepted quotes are hidden`() {
        listOf("unauthorized", "accepted", "something-new", "").forEach { state ->
            assertEquals(Quote.Hidden, mastodon(state).toPost(host).quote, state)
        }
    }

    @Test
    fun `a shallow quote with only an id is hidden`() {
        assertEquals(Quote.Hidden, mastodon("accepted", quotedStatusId = "9").toPost(host).quote)
    }

    @Test
    fun `a Pleroma quote id without the quote is hidden`() {
        val post = status(pleroma = PleromaStatusEntity(quoteId = "9", isQuoteVisible = false)).toPost(host)
        assertEquals(Quote.Hidden, post.quote)
    }

    @Test
    fun `a status quoting nothing has no quote`() {
        assertNull(status().toPost(host).quote)
        assertNull(status(pleroma = PleromaStatusEntity()).toPost(host).quote)
    }

    @Test
    fun `the quoted post's own quote is dropped`() {
        val inner = mastodon("accepted", status(id = "deep"))
        val outer = mastodon("accepted", inner.copy(id = "inner"))
        val shown = assertIs<Quote.Shown>(outer.toPost(host).quote).post
        assertEquals("inner", shown.id)
        assertNull(shown.quote)
        val viaPleroma = status(pleroma = PleromaStatusEntity(quote = inner.copy(id = "inner")))
        assertNull(assertIs<Quote.Shown>(viaPleroma.toPost(host).quote).post.quote)
    }

    @Test
    fun `a boost of a quote carries the boosted status's quote`() {
        val boosted = mastodon("accepted", status(id = "quoted")).copy(id = "original")
        val boost = status(id = "wrapper", quote = QuoteEntity(state = "pending"), reblog = boosted)
        val post: Post = boost.toPost(host)
        assertEquals("original", post.id)
        assertEquals("quoted", shownId(post.quote))
    }

    @Test
    fun `a boost of a post without a quote has none`() {
        val boost = status(id = "wrapper", quote = QuoteEntity(state = "pending"), reblog = status(id = "plain"))
        assertNull(boost.toPost(host).quote)
    }

    @Test
    fun `the quote count comes from the Mastodon fixture`() {
        assertEquals(2, fixture("quote-mastodon").toPost(host).quotesCount)
    }

    @Test
    fun `the quote count comes from the Pleroma block`() {
        assertEquals(3, fixture("quote-pleroma").toPost(host).quotesCount)
        assertEquals(3, fixture("quote-wired").toPost(host).quotesCount)
    }

    @Test
    fun `a status without a quote count has none`() {
        assertNull(fixture("status-plain").toPost(host).quotesCount)
    }

    @Test
    fun `the top-level quote count wins over the Pleroma block`() {
        val both = status(pleroma = PleromaStatusEntity(quotesCount = 3)).copy(quotesCount = 5)
        assertEquals(5, both.toPost(host).quotesCount)
    }
}
