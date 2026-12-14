package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.BackendFamily
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdmin
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdminPosts
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdminReports
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdminStats
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdminUsers
import zone.thewired.droid.protocol.activitypub.admin.pleroma.DIALECT_CONFIG_FIELDS
import zone.thewired.droid.protocol.activitypub.admin.pleroma.DialectConfigCodec
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdmin
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminAnnouncements
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminConfig
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminEmojiPacks
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminFrontends
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminModerationLog
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminPosts
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminRelays
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminReports
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminStats
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminUsers
import zone.thewired.droid.protocol.activitypub.admin.wired.WIRED_CONFIG_CODEC
import zone.thewired.droid.protocol.activitypub.admin.wired.WIRED_CONFIG_FIELDS
import zone.thewired.droid.protocol.activitypub.admin.wired.WIRED_ONLY_CONFIG_FIELDS
import zone.thewired.droid.protocol.activitypub.admin.wired.WiredAdmin
import zone.thewired.droid.protocol.activitypub.admin.wired.WiredAdminConnected
import zone.thewired.droid.protocol.activitypub.admin.wired.WiredAdminReports
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class FamilyAdminsTest {
    @Test
    fun `each family gets its admin api`() {
        val api = MockApi(emptyMap()).client

        assertIs<WiredAdmin>(familyAdminFor(BackendFamily.Wired, api, "example.social"))
        assertIs<PleromaAdmin>(familyAdminFor(BackendFamily.Pleroma, api, "example.social"))
        assertIs<PleromaAdmin>(familyAdminFor(BackendFamily.Akkoma, api, "example.social"))
        assertIs<MastodonAdmin>(familyAdminFor(BackendFamily.Mastodon, api, "example.social"))
    }

    @Test
    fun `mastodon reads reports through its own api`() {
        val api = MockApi(emptyMap()).client

        assertIs<MastodonAdminReports>(familyAdminFor(BackendFamily.Mastodon, api, "example.social").reports)
    }

    @Test
    fun `users go to each family's api`() {
        val api = MockApi(emptyMap()).client

        assertIs<PleromaAdminUsers>(familyAdminFor(BackendFamily.Wired, api, "example.social").users)
        assertIs<PleromaAdminUsers>(familyAdminFor(BackendFamily.Pleroma, api, "example.social").users)
        assertIs<MastodonAdminUsers>(familyAdminFor(BackendFamily.Mastodon, api, "example.social").users)
    }

    @Test
    fun `posts go to each family's api`() {
        val api = MockApi(emptyMap()).client

        assertIs<PleromaAdminPosts>(familyAdminFor(BackendFamily.Wired, api, "example.social").posts)
        assertIs<PleromaAdminPosts>(familyAdminFor(BackendFamily.Pleroma, api, "example.social").posts)
        assertIs<MastodonAdminPosts>(familyAdminFor(BackendFamily.Mastodon, api, "example.social").posts)
    }

    @Test
    fun `the dialect's config talks to the config api`() {
        val api = MockApi(emptyMap()).client

        assertIs<PleromaAdminConfig>(familyAdminFor(BackendFamily.Wired, api, "example.social").config)
        assertIs<PleromaAdminConfig>(familyAdminFor(BackendFamily.Pleroma, api, "example.social").config)
        assertIs<PleromaAdminConfig>(familyAdminFor(BackendFamily.Akkoma, api, "example.social").config)
    }

    @Test
    fun `wired's config uses its own codec and fields`() {
        val api = MockApi(emptyMap()).client
        val pair = ConfigValue.Tuple(listOf(ConfigValue.Text("a"), ConfigValue.Text("b")))

        val wired = assertIs<PleromaAdminConfig>(familyAdminFor(BackendFamily.Wired, api, "example.social").config)
        val pleroma = assertIs<PleromaAdminConfig>(familyAdminFor(BackendFamily.Pleroma, api, "example.social").config)

        assertNotSame(pleroma, wired)
        assertEquals(Json.parseToJsonElement("""["a","b"]"""), WIRED_CONFIG_CODEC.encode(pair))
        assertEquals(Json.parseToJsonElement("""{"tuple":["a","b"]}"""), DialectConfigCodec.PLEROMA.encode(pair))
    }

    @Test
    fun `wired's table holds the dialect's fields and its own`() {
        assertTrue(WIRED_CONFIG_FIELDS.keys.containsAll(DIALECT_CONFIG_FIELDS.keys))
        assertTrue(WIRED_CONFIG_FIELDS.keys.containsAll(WIRED_ONLY_CONFIG_FIELDS.keys))
    }

    @Test
    fun `mastodon has no config`() {
        val api = MockApi(emptyMap()).client

        assertSame(UnsupportedAdminConfig, familyAdminFor(BackendFamily.Mastodon, api, "example.social").config)
    }

    @Test
    fun `wired and pleroma manage emoji packs and mastodon does not`() {
        val api = MockApi(emptyMap()).client

        assertIs<PleromaAdminEmojiPacks>(familyAdminFor(BackendFamily.Wired, api, "example.social").emojiPacks)
        assertIs<PleromaAdminEmojiPacks>(familyAdminFor(BackendFamily.Pleroma, api, "example.social").emojiPacks)
        assertSame(
            UnsupportedAdminEmojiPacks,
            familyAdminFor(BackendFamily.Mastodon, api, "example.social").emojiPacks,
        )
    }

    @Test
    fun `wired and pleroma manage announcements and mastodon does not`() {
        val api = MockApi(emptyMap()).client

        assertIs<PleromaAdminAnnouncements>(familyAdminFor(BackendFamily.Wired, api, "example.social").announcements)
        assertIs<PleromaAdminAnnouncements>(familyAdminFor(BackendFamily.Pleroma, api, "example.social").announcements)
        assertSame(
            UnsupportedAdminAnnouncements,
            familyAdminFor(BackendFamily.Mastodon, api, "example.social").announcements,
        )
    }

    @Test
    fun `wired and pleroma manage relays and mastodon does not`() {
        val api = MockApi(emptyMap()).client

        assertIs<PleromaAdminRelays>(familyAdminFor(BackendFamily.Wired, api, "example.social").relays)
        assertIs<PleromaAdminRelays>(familyAdminFor(BackendFamily.Pleroma, api, "example.social").relays)
        assertSame(UnsupportedAdminRelays, familyAdminFor(BackendFamily.Mastodon, api, "example.social").relays)
    }

    @Test
    fun `wired and pleroma read the moderation log and mastodon does not`() {
        val api = MockApi(emptyMap()).client

        assertIs<PleromaAdminModerationLog>(familyAdminFor(BackendFamily.Wired, api, "example.social").moderationLog)
        assertIs<PleromaAdminModerationLog>(familyAdminFor(BackendFamily.Pleroma, api, "example.social").moderationLog)
        assertSame(
            UnsupportedAdminModerationLog,
            familyAdminFor(BackendFamily.Mastodon, api, "example.social").moderationLog,
        )
    }

    @Test
    fun `wired reports its Connected status and the others do not`() {
        val api = MockApi(emptyMap()).client

        assertIs<WiredAdminConnected>(familyAdminFor(BackendFamily.Wired, api, "example.social").connected)
        assertSame(UnsupportedAdminConnected, familyAdminFor(BackendFamily.Pleroma, api, "example.social").connected)
        assertSame(UnsupportedAdminConnected, familyAdminFor(BackendFamily.Mastodon, api, "example.social").connected)
    }

    @Test
    fun `pleroma counts posts and mastodon reads measures`() {
        val api = MockApi(emptyMap()).client

        assertIs<PleromaAdminStats>(familyAdminFor(BackendFamily.Wired, api, "example.social").stats)
        assertIs<PleromaAdminStats>(familyAdminFor(BackendFamily.Pleroma, api, "example.social").stats)
        assertIs<MastodonAdminStats>(familyAdminFor(BackendFamily.Mastodon, api, "example.social").stats)
    }

    @Test
    fun `wired assigns reports, pleroma does not`() {
        val api = MockApi(emptyMap()).client

        assertIs<WiredAdminReports>(familyAdminFor(BackendFamily.Wired, api, "example.social").reports)
        assertIs<PleromaAdminReports>(familyAdminFor(BackendFamily.Pleroma, api, "example.social").reports)
    }

    @Test
    fun `wired answers as the pleroma dialect does`() =
        runTest {
            val answer = MockAnswer(Fixtures.read("api/admin/own-pleroma-admin.json"))
            val mock = MockApi(mapOf(VERIFY_CREDENTIALS_PATH to answer))

            val wired = WiredAdmin(PleromaAdmin(mock.client, "example.social"), mock.client)

            assertEquals(Outcome.Success(StaffRole.ALL), wired.role())
        }

    @Test
    fun `pleroma and akkoma manage frontends and wired and mastodon do not`() {
        val api = MockApi(emptyMap()).client

        assertIs<PleromaAdminFrontends>(familyAdminFor(BackendFamily.Pleroma, api, "example.social").frontends)
        assertIs<PleromaAdminFrontends>(familyAdminFor(BackendFamily.Akkoma, api, "example.social").frontends)
        assertSame(UnsupportedAdminFrontends, familyAdminFor(BackendFamily.Wired, api, "example.social").frontends)
        assertSame(UnsupportedAdminFrontends, familyAdminFor(BackendFamily.Mastodon, api, "example.social").frontends)
    }
}
