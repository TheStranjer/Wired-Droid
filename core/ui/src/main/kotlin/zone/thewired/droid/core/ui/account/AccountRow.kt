package zone.thewired.droid.core.ui.account

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.Avatar
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.ui.text.EmojiSet
import zone.thewired.droid.core.ui.text.EmojiText

/** The space beside and between the parts of a row. */
private val ROW_PADDING = 12.dp

/** One account in a list: its avatar, its name (with custom emoji) and its handle; tapping it calls [onClick]. */
@Composable
public fun AccountRow(
    account: Author,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = ROW_PADDING, vertical = ROW_PADDING / 2),
        horizontalArrangement = Arrangement.spacedBy(ROW_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(url = account.avatarUrl, contentDescription = null)
        Column(modifier = Modifier.weight(1f)) {
            EmojiText(
                text = account.displayName.ifBlank { account.handle.toString() },
                emojis = remember(account.emojis) { EmojiSet(account.emojis) },
                color = WiredTheme.colors.foreground,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = account.handle.toString(),
                color = WiredTheme.colors.dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
