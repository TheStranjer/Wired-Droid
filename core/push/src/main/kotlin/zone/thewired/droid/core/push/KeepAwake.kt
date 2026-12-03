package zone.thewired.droid.core.push

/** Keeps the processor awake while push work runs. */
public interface KeepAwake {
    /** Holds the processor awake until [release] or a time limit. */
    public fun acquire()

    /** Lets the processor sleep again. */
    public fun release()
}
