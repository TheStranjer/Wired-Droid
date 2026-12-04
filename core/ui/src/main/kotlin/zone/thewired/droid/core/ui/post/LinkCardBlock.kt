package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.MediaThumbnail
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.LinkCard
import zone.thewired.droid.core.ui.R
import zone.thewired.droid.core.ui.richtext.RichLink

/** The corner radius of the card's box. */
private val LINK_CARD_CORNER = 4.dp

/** The width of the card's border. */
private val LINK_CARD_BORDER = 1.dp

/** The space between the card's border and what it holds. */
private val LINK_CARD_PADDING = 8.dp

/** The gap between the parts of the card. */
private val LINK_CARD_GAP = 4.dp

/** The least height of the card, so that it is large enough to tap. */
private val LINK_CARD_MIN_HEIGHT = 48.dp

/** The 16:9 shape of a card's image. */
private const val CARD_IMAGE_RATIO = 16f / 9f

/** The most lines of a card's title that are drawn. */
private const val CARD_TITLE_LINES = 2

/** The most lines of a card's description that are drawn. */
private const val CARD_DESCRIPTION_LINES = 3

/**
 * The preview [card] of the page a post links to, in a bordered box that opens the link when tapped. The image shows
 * only when [isMediaShown]; [isSensitive] covers it until tapped, as a post's own media.
 */
@Composable
internal fun LinkCardBlock(
    card: LinkCard,
    isMediaShown: Boolean,
    isSensitive: Boolean,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val open = { onAction(PostAction.OpenLink(RichLink.Url(card.url))) }
    val label = stringResource(R.string.post_card_open, card.title.ifEmpty { card.url })
    val shape = RoundedCornerShape(LINK_CARD_CORNER)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = LINK_CARD_MIN_HEIGHT)
                .border(width = LINK_CARD_BORDER, color = WiredTheme.colors.borderIdle, shape = shape)
                .clickable(onClickLabel = label, role = Role.Button, onClick = open)
                .padding(LINK_CARD_PADDING),
        verticalArrangement = Arrangement.spacedBy(LINK_CARD_GAP),
    ) {
        if (isMediaShown && card.imageUrl != null) {
            MediaThumbnail(
                previewUrl = card.imageUrl,
                description = card.imageDescription,
                isSensitive = isSensitive,
                onClick = open,
                modifier = Modifier.fillMaxWidth().aspectRatio(CARD_IMAGE_RATIO),
            )
        }
        card.providerName?.let { provider ->
            Text(
                text = provider,
                color = WiredTheme.colors.dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        if (card.title.isNotEmpty()) {
            Text(
                text = card.title,
                color = WiredTheme.colors.foreground,
                maxLines = CARD_TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
            )
        }
        if (card.description.isNotEmpty()) {
            Text(
                text = card.description,
                color = WiredTheme.colors.foreground,
                maxLines = CARD_DESCRIPTION_LINES,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** Whether this card has any text worth drawing. */
internal fun LinkCard.hasText(): Boolean = title.isNotEmpty() || description.isNotEmpty()
