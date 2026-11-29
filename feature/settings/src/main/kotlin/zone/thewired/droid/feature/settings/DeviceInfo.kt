package zone.thewired.droid.feature.settings

/** What a bug report needs to know about the app and the phone it runs on. */
public data class DeviceInfo(
    /** The app's version name. */
    val appVersion: String,
    /** The Android release the phone runs, such as `15`. */
    val androidVersion: String,
    /** The phone's maker and model. */
    val device: String,
)
