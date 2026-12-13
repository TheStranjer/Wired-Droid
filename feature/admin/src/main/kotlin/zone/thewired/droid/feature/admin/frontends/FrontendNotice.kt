package zone.thewired.droid.feature.admin.frontends

/** What the screen last did successfully, to say so. */
public sealed interface FrontendNotice {
    /** The frontend [name] was installed. */
    public data class Installed(
        /** The frontend's name. */
        val name: String,
    ) : FrontendNotice

    /** The frontend [name] became the default. */
    public data class MadeDefault(
        /** The frontend's name. */
        val name: String,
    ) : FrontendNotice
}
