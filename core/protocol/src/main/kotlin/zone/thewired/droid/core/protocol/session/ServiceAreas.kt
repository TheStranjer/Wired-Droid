package zone.thewired.droid.core.protocol.session

/**
 * The areas of a session that go beyond posts: private messages, live updates, push and settings.
 */
public interface ServiceAreas {
    /** Direct conversations and chats. */
    public val directMessages: DirectMessageApi

    /** Live updates. */
    public val streaming: StreamingApi

    /** Push registration. */
    public val push: PushApi

    /** Settings documents kept on the server. */
    public val settingsStore: SettingsStoreApi
}
