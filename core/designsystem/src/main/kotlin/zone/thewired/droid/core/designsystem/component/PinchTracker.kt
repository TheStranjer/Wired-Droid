package zone.thewired.droid.core.designsystem.component

import kotlin.math.abs

/** How far two fingers must spread or close, as a fraction, before their movement counts as a pinch. */
private const val PINCH_START = 0.05f

/**
 * Follows one two-finger gesture that started at [startScale] and turns its zoom into text scales, each one
 * passed through [snap] (which rounds to a step and keeps it in range).
 */
internal class PinchTracker(
    /** The text scale shown when the gesture began. */
    private val startScale: Float,
    /** Rounds a raw scale to the one to show. */
    private val snap: (Float) -> Float,
) {
    /** The zoom of the whole gesture so far: 1 is where it began. */
    private var zoom: Float = 1f

    /** The last scale shown, or null when the gesture never became a pinch. */
    private var last: Float? = null

    /** Whether the fingers have moved far enough to count as a pinch. */
    var isPinching: Boolean = false
        private set

    /** Takes one event's [factor] of zoom; returns the scale to show, or null while it is not a pinch yet. */
    fun onZoom(factor: Float): Float? {
        zoom *= factor
        if (abs(zoom - 1f) >= PINCH_START) isPinching = true
        val shown = if (isPinching) snap(startScale * zoom) else null
        if (shown != null) last = shown
        return shown
    }

    /** The scale the gesture ended on, or null when it never became a pinch. */
    fun result(): Float? = last
}
