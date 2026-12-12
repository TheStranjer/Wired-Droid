package zone.thewired.droid.core.testing

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.testing.session.FakeAdminApi
import zone.thewired.droid.core.testing.session.FakeDirectMessageApi
import zone.thewired.droid.core.testing.session.FakeDiscoveryApi
import zone.thewired.droid.core.testing.session.FakeEmojiApi
import zone.thewired.droid.core.testing.session.FakeFilterApi
import zone.thewired.droid.core.testing.session.FakeInteractionApi
import zone.thewired.droid.core.testing.session.FakeListApi
import zone.thewired.droid.core.testing.session.FakeNotificationApi
import zone.thewired.droid.core.testing.session.FakeProfileApi
import zone.thewired.droid.core.testing.session.FakePublishingApi
import zone.thewired.droid.core.testing.session.FakePushApi
import zone.thewired.droid.core.testing.session.FakeScrobbleApi
import zone.thewired.droid.core.testing.session.FakeSearchApi
import zone.thewired.droid.core.testing.session.FakeSettingsStoreApi
import zone.thewired.droid.core.testing.session.FakeStreamingApi
import zone.thewired.droid.core.testing.session.FakeTimelineApi

/**
 * An [AccountSession] for tests: every area is a fake that fails as unsupported until a test sets its lambdas.
 */
public class FakeAccountSession(
    override val account: AccountKey,
    override val capabilities: Capabilities = Capabilities.NONE,
) : AccountSession {
    override val timelines: FakeTimelineApi = FakeTimelineApi()
    override val profiles: FakeProfileApi = FakeProfileApi()
    override val notifications: FakeNotificationApi = FakeNotificationApi()
    override val search: FakeSearchApi = FakeSearchApi()
    override val emojis: FakeEmojiApi = FakeEmojiApi()
    override val publishing: FakePublishingApi = FakePublishingApi()
    override val interactions: FakeInteractionApi = FakeInteractionApi()
    override val scrobbles: FakeScrobbleApi = FakeScrobbleApi()
    override val filters: FakeFilterApi = FakeFilterApi()
    override val lists: FakeListApi = FakeListApi()
    override val discovery: FakeDiscoveryApi = FakeDiscoveryApi()
    override val directMessages: FakeDirectMessageApi = FakeDirectMessageApi()
    override val streaming: FakeStreamingApi = FakeStreamingApi()
    override val push: FakePushApi = FakePushApi()
    override val settingsStore: FakeSettingsStoreApi = FakeSettingsStoreApi()
    override val admin: FakeAdminApi = FakeAdminApi()
}
