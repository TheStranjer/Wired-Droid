package zone.thewired.droid.feature.compose

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.datastore.StoredDraft
import kotlin.time.Duration.Companion.seconds

/** How long the draft stays unchanged before it is saved on its own. */
private val AUTOSAVE_DELAY = 2.seconds

/** Puts back the kept draft of this context, if any, then starts saving as the reader types. */
internal suspend fun ComposeViewModel.restoreDraft() {
    keeper.restore()?.let { putBack(it) }
    dropPassedSchedule()
    isRestored = true
    // One line: the collection never ends, so a closing brace of its own would be a line that never runs.
    viewModelScope.launch { mutableState.collectLatest { saveAfterPause() } }
}

/** Saves the draft once it has stayed unchanged for [AUTOSAVE_DELAY]; a newer change cancels the wait. */
private suspend fun ComposeViewModel.saveAfterPause() {
    delay(AUTOSAVE_DELAY)
    saveDraft()
}

/**
 * Writes [stored] into the composer and brings its files back; its recipients wait for the reply target.
 * Text and warning that survived the process are newer than the kept ones, so they stay. The state mirrors
 * the fields at once, so a save right after sees them.
 */
private fun ComposeViewModel.putBack(stored: StoredDraft) {
    isDraftRestored = true
    idempotencyKey = stored.idempotencyKey
    keptAddressed = stored.addressed
    if (!hasSavedText) textField.setTextAndPlaceCursorAtEnd(stored.text)
    if (!hasSavedSpoiler) spoilerField.setTextAndPlaceCursorAtEnd(stored.spoilerText)
    mutableState.update {
        it.restoring(stored).copy(text = textField.text.toString(), spoilerText = spoilerField.text.toString())
    }
    uploads.restore(stored.media)
    debug("draft restored: ${stored.media.size} files kept, poll ${stored.poll != null}")
}

/** Keeps the draft on the device, or deletes the kept one when there is nothing to keep. */
public suspend fun ComposeViewModel.saveDraft() {
    if (isRestored) keeper.keep(mutableState.value, prefilled = prefill.value.text, idempotencyKey = idempotencyKey)
}

/** Deletes the kept draft for good; the composer is done with it. */
internal suspend fun ComposeViewModel.finishDraft() {
    keeper.finish()
}
