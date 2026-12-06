package zone.thewired.droid.feature.compose

/**
 * How many buttons the composer's tool row draws for this state. Keep it in step with the tool row in
 * `ComposeBottomBar.kt`.
 */
internal fun ComposeUiState.toolCount(): Int =
    listOf(
        true, // content warning
        isMarkdownAvailable,
        true, // visibility
        !isEdit, // language
        true, // media
        isPollAvailable,
        !isEdit, // schedule
        true, // emoji
    ).count { it }
