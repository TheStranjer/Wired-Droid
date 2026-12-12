package zone.thewired.droid.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.admin.forStaff
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.core.ui.account.LocalActiveAccountId
import zone.thewired.droid.core.ui.account.LocalCustomEmojis
import zone.thewired.droid.shell.ShellUiState

/**
 * Gives [content] the active account's capabilities, as far as its staff role allows, its id and its custom emoji,
 * read from [state].
 */
@Composable
internal fun AccountLocalsProvider(
    state: ShellUiState,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalAccountCapabilities provides
            (state.active?.run { capabilities.forStaff(state.staffRole) } ?: Capabilities.NONE),
        LocalActiveAccountId provides state.active?.run { key.userId },
        LocalCustomEmojis provides state.customEmojis,
        content = content,
    )
}
