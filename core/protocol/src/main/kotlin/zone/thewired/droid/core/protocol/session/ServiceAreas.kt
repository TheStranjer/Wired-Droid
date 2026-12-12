package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.protocol.admin.AdminApi

/**
 * The areas of a session that go beyond posts: private messages, live updates, push, settings and administration.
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

    /** Moderation and administration, for staff. */
    public val admin: AdminApi
}
