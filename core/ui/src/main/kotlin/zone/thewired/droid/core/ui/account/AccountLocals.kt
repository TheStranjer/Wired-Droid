package zone.thewired.droid.core.ui.account

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.Capabilities

/** What the active account's server can do; post cards hide what it can't. Empty outside the app. */
public val LocalAccountCapabilities: ProvidableCompositionLocal<Capabilities> =
    staticCompositionLocalOf { Capabilities.NONE }

/** The active account's custom emoji, for pickers; empty until loaded and outside the app. */
public val LocalCustomEmojis: ProvidableCompositionLocal<List<CustomEmoji>> =
    compositionLocalOf { emptyList() }
