package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update

/** Sets the language of the post to the ISO 639 [code], or to automatic for null. */
public fun ComposeViewModel.selectLanguage(code: String?) {
    mutableState.update { it.copy(language = code) }
    debug("language selected: ${code ?: "automatic"}")
}
