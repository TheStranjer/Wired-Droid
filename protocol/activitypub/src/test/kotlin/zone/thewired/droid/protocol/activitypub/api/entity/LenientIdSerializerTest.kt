package zone.thewired.droid.protocol.activitypub.api.entity

import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals

class LenientIdSerializerTest {
    @Test
    fun `reads an id sent as a number or a string`() {
        listOf("69", """"69"""").forEach { id ->
            val json = """{"group_key":"g","type":"follow","most_recent_notification_id":$id}"""

            val group = ApiJson.decodeFromString<NotificationGroupEntity>(json)

            assertEquals("69", group.mostRecentNotificationId)
        }
    }

    @Test
    fun `writes an id as a string`() {
        val group = NotificationGroupEntity(groupKey = "g", type = "follow", mostRecentNotificationId = "69")

        val json = ApiJson.encodeToString(NotificationGroupEntity.serializer(), group)

        assertEquals("""{"group_key":"g","type":"follow","most_recent_notification_id":"69"}""", json)
    }
}
