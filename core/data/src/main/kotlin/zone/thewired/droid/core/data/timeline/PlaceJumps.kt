package zone.thewired.droid.core.data.timeline

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.mapNotNull
import zone.thewired.droid.core.model.AccountKey

/**
 * Hands a [PlaceJump] to the home screen of its account. A jump waits until that screen takes it, so one asked
 * for before the screen exists is not lost; only the latest waits.
 */
public class PlaceJumps {
    /** The jump nobody has taken yet, or null. */
    private val waiting = MutableStateFlow<PlaceJump?>(null)

    /** Asks for [jump], in place of any that still waits. */
    public fun request(jump: PlaceJump) {
        waiting.value = jump
    }

    /** The jumps of [account], each taken by the first collector that sees it. */
    public fun forAccount(account: AccountKey): Flow<PlaceJump> =
        waiting.mapNotNull { jump ->
            jump?.takeIf { it.account == account && waiting.compareAndSet(expect = it, update = null) }
        }
}
