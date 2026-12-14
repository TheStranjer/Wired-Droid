package zone.thewired.droid.core.data

/** The running app's build, as the data layer needs to know it. */
public data class AppBuild(
    /** The app's versionCode; it changes with every release. */
    val versionCode: Int,
)
