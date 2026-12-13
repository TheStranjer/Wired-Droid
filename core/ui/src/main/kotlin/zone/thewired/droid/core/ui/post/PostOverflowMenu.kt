package zone.thewired.droid.core.ui.post

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.layout.Box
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
import zone.thewired.droid.core.designsystem.component.WiredDropdownMenu
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.ui.R
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.core.ui.account.LocalActiveAccountId

/** The type of what is shared: the address as plain text. */
private const val SHARED_TYPE = "text/plain"

/**
 * The `more` button at the end of a post's action row and the menu it opens: the entries of
 * [postMenuItems] for [post]. Copying, sharing and opening in the browser happen here. The rest goes to
 * [onAction]: muting another account's author and editing, pinning or unpinning an own post at once, blocking
 * them and deleting an own post once the reader has confirmed it, and reporting them once the reader has filled
 * in the report. So do a moderator's entries for other accounts' posts, deleting only once confirmed.
 */
@Composable
internal fun PostOverflowMenu(
    post: Post,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasEditing = LocalAccountCapabilities.current.has(Capability.Editing)
    val isModerator = LocalAccountCapabilities.current.has(Capability.AdminPosts)
    val items =
        postMenuItems(
            post = post,
            isOwn = post.author.id == LocalActiveAccountId.current,
            canEdit = hasEditing,
            canModerate = isModerator,
        )
    var isOpen by rememberSaveable { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf<PostMenuItem?>(null) }
    val perform =
        rememberMenuPerformer(url = post.url.orEmpty(), onAction = onAction, onConfirm = { confirming = it })
    Box(modifier = modifier) {
        GlyphButton(
            glyph = Glyph.More,
            label = stringResource(R.string.post_more),
            onClick = { isOpen = true },
        )
        if (isOpen) OverlayPresence()
        WiredDropdownMenu(
            isExpanded = isOpen,
            onDismissRequest = { isOpen = false },
            containerColor = WiredTheme.colors.barBackground,
        ) {
            items.forEach { item ->
                PostMenuEntry(
                    item = item,
                    onClick = {
                        isOpen = false
                        perform(item)
                    },
                )
            }
        }
        PostMenuDialogs(
            confirming = confirming,
            post = post,
            onAction = onAction,
            onDismiss = { confirming = null },
        )
    }
}

/** The menu's line for [item]; a tap runs [onClick]. */
@Composable
private fun PostMenuEntry(
    item: PostMenuItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = stringResource(item.label),
                style = MaterialTheme.typography.labelLarge,
                color = WiredTheme.colors.foreground,
            )
        },
        onClick = onClick,
        modifier = modifier,
    )
}

/**
 * The question the entry [confirming] asks before it is carried out on [post], if it asks one. Confirming
 * hands the action to [onAction]; either answer runs [onDismiss].
 */
@Composable
private fun PostMenuDialogs(
    confirming: PostMenuItem?,
    post: Post,
    onAction: (PostAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val confirm: (PostMenuAction) -> Unit = { action ->
        onDismiss()
        onAction(action)
    }
    if (confirming == PostMenuItem.Delete) {
        PostConfirmDialog(
            title = stringResource(R.string.post_delete_title),
            body = stringResource(R.string.post_delete_body),
            confirmLabel = stringResource(R.string.post_delete),
            onConfirm = { confirm(PostMenuAction.Delete) },
            onDismiss = onDismiss,
            modifier = modifier,
        )
    } else if (confirming == PostMenuItem.BlockAuthor) {
        PostConfirmDialog(
            title = stringResource(R.string.post_block_title, post.author.handle.toString()),
            body = stringResource(R.string.post_block_body),
            confirmLabel = stringResource(R.string.post_block),
            onConfirm = { confirm(PostMenuAction.BlockAuthor) },
            onDismiss = onDismiss,
            modifier = modifier,
        )
    } else if (confirming == PostMenuItem.ModerateDelete) {
        PostConfirmDialog(
            title = stringResource(R.string.post_moderate_delete_title),
            body = stringResource(R.string.post_moderate_delete_body),
            confirmLabel = stringResource(R.string.post_delete),
            onConfirm = { confirm(PostModeration.Delete) },
            onDismiss = onDismiss,
            modifier = modifier,
        )
    } else if (confirming == PostMenuItem.Report) {
        ReportDialog(
            post = post,
            onSend = { comment, isForwarded ->
                confirm(PostMenuAction.Report(comment = comment, isForwarded = isForwarded))
            },
            onDismiss = onDismiss,
            modifier = modifier,
        )
    }
}

/**
 * What choosing an entry does: with the post's address [url], by handing [onAction] what needs no question, or
 * by asking first with [onConfirm].
 */
@Composable
private fun rememberMenuPerformer(
    url: String,
    onAction: (PostAction) -> Unit,
    onConfirm: (PostMenuItem) -> Unit,
): (PostMenuItem) -> Unit {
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

            PostMenuItem.ShowLess -> {
                onAction(PostMenuAction.ShowLess)
            }

            PostMenuItem.Edit -> {
                onAction(PostAction.Edit)
            }

            PostMenuItem.MuteAuthor -> {
                onAction(PostMenuAction.MuteAuthor)
            }

            PostMenuItem.Pin, PostMenuItem.Unpin -> {
                onAction(PostMenuAction.TogglePin)
            }

            PostMenuItem.ModerateSensitive,
            PostMenuItem.ModerateUnsensitive,
            PostMenuItem.ModerateUnlisted,
            PostMenuItem.ModerateFollowersOnly,
            -> {
                item.moderation?.let(onAction)
            }

            PostMenuItem.Delete, PostMenuItem.BlockAuthor, PostMenuItem.Report, PostMenuItem.ModerateDelete -> {
                onConfirm(item)
            }
        }
    }
}
