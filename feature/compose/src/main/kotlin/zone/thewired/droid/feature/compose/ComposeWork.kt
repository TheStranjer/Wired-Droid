package zone.thewired.droid.feature.compose

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Whether this draft holds something the reader would lose track of: worth keeping, as a kept draft is, where
 * a content warning the composer wrote itself, as [prefill] says, does not count.
 */
internal fun ComposeUiState.isUnsent(prefill: Prefill): Boolean {
    val written = if (spoilerText == prefill.spoilerText) copy(spoilerText = "") else this
    return written.isWorthKeeping(prefill.text)
}

/**
 * Tells [onChange], now and after each change, whether the draft is unsent and whether it is being sent or a
 * file of it uploaded. It goes on while the composer is hidden, until the view model is cleared; a new call
 * replaces the one told before. A draft that was sent or discarded is not unsent.
 */
internal fun ComposeViewModel.reportWork(onChange: (hasUnsentText: Boolean, isSending: Boolean) -> Unit) {
    workReport?.cancel()
    workReport =
        viewModelScope.launch {
            combine(mutableState, prefill) { draft, written ->
                val isUnsent = !keeper.isFinished && draft.isUnsent(written)
                isUnsent to (draft.isSending || draft.isAwaitingMedia)
            }.distinctUntilChanged()
                .collect { (isUnsent, isSending) ->
                    debug("work changed: unsent $isUnsent, in flight $isSending")
                    onChange(isUnsent, isSending)
                }
        }
}
