package zone.thewired.droid.protocol.activitypub.nodeinfo

import kotlinx.serialization.json.Json
import zone.thewired.droid.core.testing.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NodeInfoDocumentTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun links(vararg rels: String): NodeInfoLinks =
        NodeInfoLinks(rels.map { NodeInfoLinks.Link(rel = it, href = "https://a.test/$it") })

    @Test
    fun `reads a recorded document`() {
        val document = json.decodeFromString<NodeInfoDocument>(Fixtures.read("nodeinfo/wired1.nodeinfo.json"))
        assertEquals("2.1", document.version)
        assertEquals("wired", document.software.name)
        assertEquals(true, "pleroma_chat_messages" in document.features)
        assertEquals(setOf("text/plain", "text/html", "text/markdown"), document.postFormats)
    }

    @Test
    fun `features are empty without metadata, without a list, and skip non-strings`() {
        val bare = """{"version":"2.0","software":{"name":"x"}}"""
        val notList = """{"version":"2.0","software":{"name":"x"},"metadata":{"features":"polls"}}"""
        val mixed = """{"version":"2.0","software":{"name":"x"},"metadata":{"features":["polls",3,{"a":1}]}}"""
        assertEquals(emptySet(), json.decodeFromString<NodeInfoDocument>(bare).features)
        assertEquals(emptySet(), json.decodeFromString<NodeInfoDocument>(notList).features)
        assertEquals(setOf("polls"), json.decodeFromString<NodeInfoDocument>(mixed).features)
        assertEquals("", json.decodeFromString<NodeInfoDocument>(bare).software.version)
        val formats = """{"version":"2.0","software":{"name":"x"},"metadata":{"postFormats":["text/plain",1]}}"""
        assertEquals(emptySet(), json.decodeFromString<NodeInfoDocument>(bare).postFormats)
        assertEquals(setOf("text/plain"), json.decodeFromString<NodeInfoDocument>(formats).postFormats)
    }

    @Test
    fun `picks the newest 2_x link and ignores other schemas`() {
        val schema = "http://nodeinfo.diaspora.software/ns/schema/"
        val chosen = links("${schema}2.0", "${schema}2.1", "${schema}1.0", "https://example.test/other").newest2x
        assertEquals("https://a.test/${schema}2.1", chosen)
        assertEquals(4, links("${schema}2.0", "${schema}2.1", "${schema}1.0", "x").links.size)
        assertNull(links("${schema}1.1").newest2x)
    }
}
