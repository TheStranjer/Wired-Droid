package zone.thewired.droid.feature.dms

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.MediaThumbnail
import zone.thewired.droid.core.designsystem.component.RelativeTime
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.richtext.RichTextParser
import zone.thewired.droid.core.ui.richtext.RichContent
import zone.thewired.droid.core.ui.richtext.RichText
import kotlin.time.Instant

/** The widest a message gets, so that a long one leaves room on the other side. */
private val BUBBLE_MAX_WIDTH = 320.dp

/** The space around the screen's messages and inside them. */
private val BUBBLE_PADDING = 8.dp

/** The width of the line around a message. */
private val BUBBLE_BORDER = 1.dp

/** The width-to-height ratio of a picture. */
private const val PICTURE_RATIO = 16f / 9f

/**
 * One message: right-aligned with an accent border when it is [isOwn], left-aligned with an idle
 * border otherwise. Its text goes through the rich-text renderer, its file shows as a thumbnail and
 * its age is shown against [now].
 */
@Composable
internal fun MessageBubble(
    message: ChatMessage,
    isOwn: Boolean,
    now: Instant,
    actions: ChatActions,
    modifier: Modifier = Modifier,
) {
    val content =
        remember(message.content, message.emojis) {
            RichContent(RichTextParser.parse(message.content, message.emojis.associate { it.shortcode to it.url }))
        }
    val borderColor = if (isOwn) WiredTheme.colors.accent else WiredTheme.colors.borderIdle
    Box(
        modifier = modifier.fillMaxWidth().padding(BUBBLE_PADDING),
        contentAlignment = if (isOwn) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = BUBBLE_MAX_WIDTH)
                    .border(width = BUBBLE_BORDER, color = borderColor)
                    .padding(BUBBLE_PADDING),
            verticalArrangement = Arrangement.spacedBy(BUBBLE_PADDING),
        ) {
            if (message.content.isNotBlank()) {
                RichText(content = content, onLinkClick = actions.onLinkClick)
            }
            message.attachment?.let { attachment ->
                MediaThumbnail(
                    previewUrl = attachment.previewUrl ?: attachment.url,
                    description = attachment.description,
                    isSensitive = false,
                    onClick = { actions.onOpenAttachment(attachment) },
                    modifier = Modifier.fillMaxWidth().aspectRatio(PICTURE_RATIO),
                )
            }
            RelativeTime(then = message.createdAt, now = now)
        }
    }
}
