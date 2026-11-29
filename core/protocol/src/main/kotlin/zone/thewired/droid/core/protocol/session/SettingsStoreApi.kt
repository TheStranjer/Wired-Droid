package zone.thewired.droid.core.protocol.session

/**
 * Per-app settings documents kept on the server, so they follow the account.
 */
public interface SettingsStoreApi {
    /** The JSON document stored under [app], or null when there is none. */
    public suspend fun read(app: String): Outcome<String?>

    /** Stores the JSON document [json] under [app], replacing any earlier one. */
    public suspend fun write(
        app: String,
        json: String,
    ): Outcome<Unit>
}
