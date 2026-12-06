package zone.thewired.droid.protocol.activitypub.api.entity

import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RelationshipEntityTest {
    private val relationships =
        ApiJson.decodeFromString<List<RelationshipEntity>>(Fixtures.read("api/relationships.json"))

    @Test
    fun `reads one relationship and ignores unknown keys`() {
        val relationship = relationships.first()
        assertEquals("109301234567890456", relationship.id)
        assertTrue(relationship.isFollowing)
        assertTrue(relationship.isFollowedBy)
        assertFalse(relationship.isRequested)
        assertFalse(relationship.isBlocking)
        assertFalse(relationship.isMuting)
        assertFalse(relationship.isBlockedBy)
        assertFalse(relationship.isRequestedBy)
    }

    @Test
    fun `reads blocked_by and requested_by from the fixture`() {
        assertEquals(listOf(false, true, false), relationships.map { it.isBlockedBy })
        assertEquals(listOf(false, false, true), relationships.map { it.isRequestedBy })
    }

    @Test
    fun `reads a pending request, a block and a mute`() {
        val json = """{"id":"7","requested":true,"blocking":true,"muting":true}"""
        val relationship = ApiJson.decodeFromString<RelationshipEntity>(json)
        assertTrue(relationship.isRequested)
        assertTrue(relationship.isBlocking)
        assertTrue(relationship.isMuting)
        assertFalse(relationship.isFollowing)
        assertFalse(relationship.isFollowedBy)
    }

    @Test
    fun `falls back to no relationship when only the id is present`() {
        val bare = ApiJson.decodeFromString<RelationshipEntity>("""{"id":"7"}""")
        assertEquals(RelationshipEntity(id = "7"), bare)
        assertFalse(bare.isBlockedBy)
        assertFalse(bare.isRequestedBy)
    }
}
