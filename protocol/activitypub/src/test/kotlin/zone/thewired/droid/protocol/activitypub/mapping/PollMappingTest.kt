package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.PollOption
import zone.thewired.droid.protocol.activitypub.api.entity.PollEntity
import zone.thewired.droid.protocol.activitypub.api.entity.PollOptionEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class PollMappingTest {
    @Test
    fun `maps every poll field`() {
        val entity =
            PollEntity(
                id = "p1",
                expiresAt = "2026-11-28T18:00:00.000Z",
                isExpired = true,
                isMultiple = true,
                votesCount = 12,
                votersCount = 9,
                options = listOf(PollOptionEntity("Yes", 7), PollOptionEntity("No", null)),
                hasVoted = true,
                ownVotes = listOf(1),
            )
        val expected =
            Poll(
                id = "p1",
                options = listOf(PollOption("Yes", 7), PollOption("No", null)),
                expiresAt = Instant.parse("2026-11-28T18:00:00Z"),
                isExpired = true,
                isMultipleChoice = true,
                votesCount = 12,
                votersCount = 9,
                ownVotes = listOf(1),
                hasVoted = true,
            )
        assertEquals(expected, entity.toPoll())
    }

    @Test
    fun `maps a bare poll with no expiry or voters`() {
        val expected =
            Poll(
                id = "p2",
                options = emptyList(),
                expiresAt = null,
                isExpired = false,
                isMultipleChoice = false,
                votesCount = 0,
                votersCount = null,
                ownVotes = emptyList(),
                hasVoted = false,
            )
        assertEquals(expected, PollEntity(id = "p2").toPoll())
    }

    @Test
    fun `maps an unparseable expiry to null`() {
        assertEquals(null, PollEntity(id = "p3", expiresAt = "soon").toPoll().expiresAt)
    }
}
