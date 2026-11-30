package zone.thewired.droid.core.ui.time

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The current time, read from [clock] and read again every [tick], so ages such as "5m" stay right
 * while a screen is open. Screens take `now` as a parameter and only routes call this, which keeps
 * screenshot tests deterministic.
 */
@Composable
public fun rememberNow(
    clock: Clock = Clock.System,
    tick: Duration = 1.minutes,
): Instant {
    val now =
        produceState(initialValue = clock.now(), clock, tick) {
            while (isActive) {
                delay(tick)
                value = clock.now()
            }
        }
    return now.value
}
