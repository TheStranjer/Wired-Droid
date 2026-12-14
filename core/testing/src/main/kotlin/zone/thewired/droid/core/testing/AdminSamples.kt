package zone.thewired.droid.core.testing

import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.admin.AdminFrontend
import zone.thewired.droid.core.protocol.admin.AdminLogEntry
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.protocol.admin.AdminRelay
import zone.thewired.droid.core.protocol.admin.AdminStat
import zone.thewired.droid.core.protocol.admin.AdminStatKind
import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import zone.thewired.droid.core.protocol.admin.EmbeddingRun
import zone.thewired.droid.core.protocol.admin.EmbeddingStatus
import zone.thewired.droid.core.protocol.admin.LearningStatus
import zone.thewired.droid.core.protocol.admin.TrainedModel
import kotlin.time.Instant

/** Sample admin data for tests of the admin screens. */
public object AdminSamples {
    /** What [announcement] says: sample server data, not the app's own wording. */
    private const val ANNOUNCEMENT_TEXT = "Maintenance tonight"

    /** A shared pack called [name] holding [emojiCount] emoji. */
    public fun emojiPack(
        name: String = "blobs",
        emojiCount: Int = 2,
    ): AdminEmojiPack =
        AdminEmojiPack(
            name = name,
            metadata =
                AdminEmojiPackMetadata(
                    description = "Blob emoji",
                    license = "Apache 2.0",
                    homepage = "https://blobs.example",
                    isShared = true,
                    isDownloadable = true,
                ),
            emojiCount = emojiCount,
        )

    /** The emoji [shortcode] of the pack "blobs" on example.social. */
    public fun packEmoji(shortcode: String = "blob"): AdminPackEmoji =
        AdminPackEmoji(
            shortcode = shortcode,
            fileName = "$shortcode.png",
            url = "https://example.social/emoji/blobs/$shortcode.png",
        )

    /** An announcement [id] that starts on 2026-12-24 18:00 UTC and never ends. */
    public fun announcement(id: String = "1"): AdminAnnouncement =
        AdminAnnouncement(
            id = id,
            text = ANNOUNCEMENT_TEXT,
            startsAt = Instant.parse("2026-12-24T18:00:00Z"),
            endsAt = null,
            isAllDay = false,
            publishedAt = Instant.parse("2026-12-20T10:00:00Z"),
        )

    /** The frontend [name], installed at "stable" when [isInstalled]. */
    public fun frontend(
        name: String = "admin-fe",
        isInstalled: Boolean = true,
    ): AdminFrontend =
        AdminFrontend(
            name = name,
            ref = "stable",
            repository = "https://git.example/$name",
            isInstalled = isInstalled,
            installedRefs = if (isInstalled) listOf("stable") else emptyList(),
        )

    /** The relay [actor], accepted when [isFollowedBack]. */
    public fun relay(
        actor: String = "https://relay.example/actor",
        isFollowedBack: Boolean = true,
    ): AdminRelay = AdminRelay(actor = actor, isFollowedBack = isFollowedBack)

    /** A few numbers about a server: two post counts and its active users. */
    public fun stats(): List<AdminStat> =
        listOf(
            AdminStat(kind = AdminStatKind.PublicPosts, value = 120),
            AdminStat(kind = AdminStatKind.DirectPosts, value = 4),
            AdminStat(kind = AdminStatKind.ActiveUsers, value = 23),
        )

    /** A log entry [id]: the admin deactivated @spammer at 2025-12-12 12:00 UTC. */
    public fun logEntry(id: String = "1"): AdminLogEntry =
        AdminLogEntry(
            id = id,
            message = "@admin deactivated users: @spammer",
            action = "deactivate",
            actor = "admin",
            time = Instant.fromEpochSeconds(epochSeconds = 1_765_540_800L),
        )

    /** A passive server: text comparison has run once, images are not set up, and learning has a model. */
    public fun connectedStatus(): ConnectedStatus =
        ConnectedStatus(
            mode = "passive",
            text =
                EmbeddingStatus(
                    isConfigured = true,
                    isEnabled = true,
                    model = "3f2a9c",
                    embedded = 1234,
                    lastRun =
                        EmbeddingRun(
                            ranAt = Instant.parse("2026-12-13T10:00:00Z"),
                            embedded = 256,
                            millis = 8123,
                            peakMemoryKb = 612_000,
                            error = null,
                        ),
                ),
            image =
                EmbeddingStatus(
                    isConfigured = false,
                    isEnabled = false,
                    model = null,
                    embedded = 0,
                    lastRun = null,
                ),
            learning =
                LearningStatus(
                    isEnabled = true,
                    activeModel =
                        TrainedModel(
                            trainedAt = Instant.parse("2026-12-12T03:00:00Z"),
                            rows = 4821,
                            aucModel = 0.71,
                            aucBaseline = 0.66,
                            isActivated = null,
                        ),
                    lastTraining = null,
                ),
            followsFromConnected = 12,
        )
}
