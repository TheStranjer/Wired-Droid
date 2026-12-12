package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.GroupedNotificationsEntity
import zone.thewired.droid.protocol.activitypub.api.entity.NotificationGroupEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NotificationGroupMappingTest {
    /** Builds an envelope of one reaction group of three, with the given [emoji] and [emojiUrl]. */
    private fun envelope(
        emoji: String?,
        emojiUrl: String?,
    ): GroupedNotificationsEntity =
        GroupedNotificationsEntity(
            accounts = listOf(AccountEntity(id = "2", username = "u", acct = "u")),
            notificationGroups =
                listOf(
                    NotificationGroupEntity(
                        groupKey = "g1",
                        notificationsCount = 3,
                        type = "pleroma:emoji_reaction",
                        mostRecentNotificationId = "9",
                        sampleAccountIds = listOf("2"),
                        emoji = emoji,
                        emojiUrl = emojiUrl,
                    ),
                ),
        )

    @Test
    fun `a grouped custom reaction holds the bare shortcode`() {
        val url = "https://poster.place/client/emoji/anime/jahy_smug.gif"
        assertEquals(
            Reaction(emoji = "jahy_smug", url = url, count = 3, isMine = false),
            envelope(":jahy_smug:", url).toGroups(SAMPLE_HOST).single().reaction,
        )
    }

    @Test
    fun `a group without an emoji has no reaction`() {
        assertNull(envelope(null, null).toGroups(SAMPLE_HOST).single().reaction)
    }
}
