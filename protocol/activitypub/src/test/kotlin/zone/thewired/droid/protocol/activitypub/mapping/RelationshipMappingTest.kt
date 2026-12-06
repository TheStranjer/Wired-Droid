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
            listOf(
                Relationship(
                    accountId = "109301234567890456",
                    isFollowing = true,
                    isFollowedBy = true,
                    isRequested = false,
                    isBlocking = false,
                    isMuting = false,
                ),
                Relationship(
                    accountId = "109301234567890457",
                    isFollowing = false,
                    isFollowedBy = false,
                    isRequested = false,
                    isBlocking = false,
                    isMuting = false,
                    isBlockedBy = true,
                ),
                Relationship(
                    accountId = "109301234567890458",
                    isFollowing = false,
                    isFollowedBy = false,
                    isRequested = false,
                    isBlocking = false,
                    isMuting = false,
                    isRequestedBy = true,
                ),
            )
        assertEquals(expected, entities.map { it.toRelationship() })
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

    @Test
    fun `maps blocked-by and requested-by and defaults them to false`() {
        val both = RelationshipEntity(id = "7", isBlockedBy = true, isRequestedBy = true).toRelationship()
        assertEquals(true, both.isBlockedBy)
        assertEquals(true, both.isRequestedBy)
        val bare = RelationshipEntity(id = "7").toRelationship()
        assertEquals(false, bare.isBlockedBy)
        assertEquals(false, bare.isRequestedBy)
    }
}
