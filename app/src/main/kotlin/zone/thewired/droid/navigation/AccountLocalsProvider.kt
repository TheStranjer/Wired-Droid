package zone.thewired.droid.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.core.ui.account.LocalCustomEmojis
import zone.thewired.droid.shell.ShellUiState

/** Gives [content] the active account's capabilities and custom emoji, read from [state]. */
@Composable
internal fun AccountLocalsProvider(
    state: ShellUiState,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalAccountCapabilities provides (state.active?.capabilities ?: Capabilities.NONE),
        LocalCustomEmojis provides state.customEmojis,
        content = content,
    )
}
