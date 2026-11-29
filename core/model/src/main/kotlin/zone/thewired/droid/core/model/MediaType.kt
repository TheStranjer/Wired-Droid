package zone.thewired.droid.core.model

/**
 * The kind of file a media attachment holds.
 */
public enum class MediaType {
    /** A still image. */
    Image,

    /** A video with or without sound. */
    Video,

    /** A short silent looping video, shown like an animated image. */
    Gifv,

    /** A sound file. */
    Audio,

    /** Anything else, or a type this client does not know. */
    Unknown,
}
