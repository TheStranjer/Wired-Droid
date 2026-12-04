package zone.thewired.droid.feature.scrobble

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

/** Types [text] into [field] and lets the view model mirror it into its state, as a running app does. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.typeInto(
    field: TextFieldState,
    text: String,
) {
    field.setTextAndPlaceCursorAtEnd(text)
    Snapshot.sendApplyNotifications()
    runCurrent()
}
