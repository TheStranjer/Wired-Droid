package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** Stacks [content] once per theme, each on its own background, for screenshots. */
@Composable
internal fun EveryTheme(content: @Composable (ThemeName) -> Unit) {
    Column {
        ThemeName.entries.forEach { theme ->
            WiredTheme(theme) {
                Box(Modifier.background(WiredTheme.colors.background)) { content(theme) }
            }
        }
    }
}
