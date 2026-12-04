package zone.thewired.droid.core.ui.post

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.R

/** The type of what is shared: the address as plain text. */
private const val SHARED_TYPE = "text/plain"

/**
 * The `more` button at the end of a post's action row and the menu it opens: the entries of
 * [postMenuItems] for [post]. Copying, sharing and opening in the browser happen here; nothing reaches
 * the view model. Nothing shows when no entry applies.
 */
@Composable
internal fun PostOverflowMenu(
    post: Post,
    modifier: Modifier = Modifier,
) {
    val items = postMenuItems(post)
    if (items.isEmpty()) return
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val perform = rememberMenuPerformer(url = post.url.orEmpty())
    Box(modifier = modifier) {
        GlyphButton(
            glyph = Glyph.More,
            label = stringResource(R.string.post_more),
            onClick = { isOpen = true },
        )
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            containerColor = WiredTheme.colors.barBackground,
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(item.label),
                            style = MaterialTheme.typography.labelLarge,
                            color = WiredTheme.colors.foreground,
                        )
                    },
                    onClick = {
                        isOpen = false
                        perform(item)
                    },
                )
            }
        }
    }
}

/** What choosing an entry does with the post's address [url]. */
@Composable
private fun rememberMenuPerformer(url: String): (PostMenuItem) -> Unit {
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val copied = stringResource(R.string.post_link_copied)
    return { item ->
        when (item) {
            PostMenuItem.CopyLink -> {
                scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(copied, url))) }
            }

            PostMenuItem.Share -> {
                val send = Intent(Intent.ACTION_SEND).setType(SHARED_TYPE).putExtra(Intent.EXTRA_TEXT, url)
                context.startActivity(Intent.createChooser(send, null))
            }

            PostMenuItem.OpenInBrowser -> {
                uriHandler.openUri(url)
            }
        }
    }
}
