package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.RelationshipEntity
import kotlin.test.Test
import kotlin.test.assertEquals

class RelationshipMappingTest {
    @Test
    fun `maps the relationships fixture`() {
        val entities = ApiJson.decodeFromString<List<RelationshipEntity>>(Fixtures.read("api/relationships.json"))
        val expected =
            Relationship(
                accountId = "109301234567890456",
                isFollowing = true,
                isFollowedBy = true,
                isRequested = false,
                isBlocking = false,
                isMuting = false,
            )
        assertEquals(listOf(expected), entities.map { it.toRelationship() })
    }

    @Test
    fun `maps the pending blocking and muting flags`() {
        val entity = RelationshipEntity(id = "7", isRequested = true, isBlocking = true, isMuting = true)
        val expected =
            Relationship(
                accountId = "7",
                isFollowing = false,
                isFollowedBy = false,
                isRequested = true,
                isBlocking = true,
                isMuting = true,
            )
        assertEquals(expected, entity.toRelationship())
    }
}
