package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Watches every gesture over what it modifies before its children do: two fingers that spread or close
 * become text scales, given to [onScale] as they change and to [onEnd] when the last finger lifts. Once a
 * gesture counts as a pinch its events are consumed, so nothing under it scrolls; one finger passes through.
 * [startScale] and [snap] are read when each gesture begins.
 */
internal fun Modifier.pinchToScale(
    startScale: () -> Float,
    snap: (Float) -> Float,
    onScale: (Float) -> Unit,
    onEnd: (Float) -> Unit,
): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val tracker = PinchTracker(startScale = startScale(), snap = snap)
            trackPinch(tracker = tracker, onScale = onScale)
            tracker.result()?.let(onEnd)
        }
    }

/** Follows one gesture until every finger is up, feeding two-finger zoom to [tracker] and its scales to [onScale]. */
private suspend fun AwaitPointerEventScope.trackPinch(
    tracker: PinchTracker,
    onScale: (Float) -> Unit,
) {
    do {
        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
        val isTwoFingers = event.changes.count { it.pressed } >= 2
        if (isTwoFingers) tracker.onZoom(event.calculateZoom())?.let(onScale)
        if (isTwoFingers && tracker.isPinching) event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
}
