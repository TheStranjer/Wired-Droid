package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update

/** Switches the text between Markdown and plain text. */
public fun ComposeViewModel.toggleMarkdown() {
    mutableState.update { it.copy(isMarkdown = !it.isMarkdown) }
}
