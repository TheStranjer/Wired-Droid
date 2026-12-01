package zone.thewired.droid.core.ui.post

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Quote
import kotlin.time.Instant

/** The post [post] drawn as a quote would show it, for a composer that is about to quote it; it can't be tapped. */
@Composable
public fun QuotedPostPreview(
    post: Post,
    now: Instant,
    modifier: Modifier = Modifier,
) {
    QuoteBlock(quote = Quote.Shown(post), now = now, onAction = {}, modifier = modifier)
}
