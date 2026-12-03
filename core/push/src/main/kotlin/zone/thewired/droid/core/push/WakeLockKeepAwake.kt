package zone.thewired.droid.core.push

import android.content.Context
import android.os.PowerManager

/** The name the wake lock shows under in the system's battery reports. */
private const val WAKE_LOCK_TAG = "WiredDroid:push"

/** The longest one [WakeLockKeepAwake.acquire] holds the processor awake. */
private const val TIMEOUT_MILLIS = 60_000L

/** A [KeepAwake] over a partial wake lock, counted so that overlapping work holds it until the last release. */
internal class WakeLockKeepAwake(
    /** The application context the power manager comes from. */
    context: Context,
) : KeepAwake {
    /** The lock every acquire and release goes to. */
    private val lock: PowerManager.WakeLock =
        context
            .getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
            .apply { setReferenceCounted(true) }

    override fun acquire() {
        lock.acquire(TIMEOUT_MILLIS)
    }

    override fun release() {
        // The time limit may have let go already; releasing an unheld lock throws.
        if (lock.isHeld) lock.release()
    }
}
