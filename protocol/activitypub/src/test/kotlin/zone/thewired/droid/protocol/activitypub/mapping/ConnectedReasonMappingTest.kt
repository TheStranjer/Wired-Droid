package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.ConnectedReason
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.ConnectedReasonEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ConnectedReasonMappingTest {
    private val host = "example.social"

    private fun timeline(): List<Post> =
        ApiJson
            .decodeFromString<List<StatusEntity>>(Fixtures.read("api/timeline-connected-wired.json"))
            .map { it.toPost(host) }

    private fun decode(json: String): Post = ApiJson.decodeFromString<StatusEntity>(json).toPost(host)

    /** A status with only what decoding needs, plus the `wired` block and boosted status given. */
    private fun status(
        id: String,
        wired: String = "null",
        reblog: String = "null",
    ): String {
        val account = """{"id": "7", "username": "min", "acct": "min@small.example"}"""
        val required = """"id": "$id", "created_at": "2026-11-23T12:00:00.000Z", "account": $account"""
        return """{$required, "wired": $wired, "reblog": $reblog}"""
    }

    /** A `wired` block that gives these plain reason kinds. */
    private fun block(vararg kinds: String): String {
        val reasons = kinds.joinToString { """{"kind": "$it"}""" }
        return """{"connected": {"reasons": [$reasons]}}"""
    }

    @Test
    fun `reads each connected post's reasons in the server's order`() {
        val expected =
            listOf(
                ConnectedReason.SocialProof(3),
                ConnectedReason.Tag("frieren"),
                ConnectedReason.Trending("poster.place"),
            )
        assertEquals(expected, timeline()[0].connectedReasons)
    }

    @Test
    fun `ignores reason kinds it does not know`() {
        val expected = listOf(ConnectedReason.Followed, ConnectedReason.NewAuthor, ConnectedReason.Similar)
        assertEquals(expected, timeline()[1].connectedReasons)
    }

    @Test
    fun `reads the similar reason`() {
        assertEquals(ConnectedReason.Similar, ConnectedReasonEntity(kind = "similar").toConnectedReason())
    }

    @Test
    fun `trending without a domain means the reader's own server`() {
        val expected =
            listOf(ConnectedReason.Exploration, ConnectedReason.Trending(null), ConnectedReason.Affinity)
        assertEquals(expected, timeline()[2].connectedReasons)
    }

    @Test
    fun `keeps at most three reasons`() {
        val post = decode(status(id = "555", wired = block("followed", "affinity", "exploration", "new_author")))
        val expected = listOf(ConnectedReason.Followed, ConnectedReason.Affinity, ConnectedReason.Exploration)
        assertEquals(expected, post.connectedReasons)
    }

    @Test
    fun `drops a social proof without a count and a tag without a name`() {
        assertNull(ConnectedReasonEntity(kind = "social_proof").toConnectedReason())
        assertNull(ConnectedReasonEntity(kind = "social_proof", count = 0).toConnectedReason())
        assertNull(ConnectedReasonEntity(kind = "tag").toConnectedReason())
        assertNull(ConnectedReasonEntity(kind = "tag", tag = " ").toConnectedReason())
    }

    @Test
    fun `a status without the block has no reasons`() {
        assertEquals(emptyList(), decode(Fixtures.read("api/status-minimal.json")).connectedReasons)
        assertEquals(emptyList(), decode(Fixtures.read("api/status-plain.json")).connectedReasons)
    }

    @Test
    fun `a boost keeps the wrapper's reasons, else the boosted status's`() {
        val onWrapper = decode(status(id = "900", wired = block("followed"), reblog = status(id = "901")))
        val onInner = decode(status(id = "902", reblog = status(id = "903", wired = block("affinity"))))
        assertEquals(listOf(ConnectedReason.Followed), onWrapper.connectedReasons)
        assertEquals(listOf(ConnectedReason.Affinity), onInner.connectedReasons)
    }
}
