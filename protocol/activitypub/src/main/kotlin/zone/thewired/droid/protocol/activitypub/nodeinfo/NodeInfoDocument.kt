package zone.thewired.droid.protocol.activitypub.nodeinfo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The parts of a NodeInfo 2.x document this client reads. */
@Serializable
internal data class NodeInfoDocument(
    /** The NodeInfo schema version, e.g. `2.1`. */
    val version: String,
    /** The software block. */
    val software: Software,
    /** The free-form metadata block; Pleroma-dialect servers list `features` here. */
    val metadata: JsonObject? = null,
) {
    /** The software block of a NodeInfo document. */
    @Serializable
    data class Software(
        /** The software's name. */
        val name: String,
        /** The software's version; empty when the server leaves it out. */
        val version: String = "",
    )

    /** The feature strings in `metadata.features`; empty when absent or not a list of strings. */
    val features: Set<String>
        get() = metadataStrings(key = "features")

    /** The formats posts may be written in, from `metadata.postFormats` (e.g. `text/markdown`); empty when absent. */
    val postFormats: Set<String>
        get() = metadataStrings(key = "postFormats")
}

/** The strings in the list at [key] of the metadata block, skipping anything else; empty when absent. */
private fun NodeInfoDocument.metadataStrings(key: String): Set<String> =
    (metadata?.get(key) as? JsonArray)
        .orEmpty()
        .mapNotNull { (it as? JsonPrimitive)?.takeIf { primitive -> primitive.isString }?.content }
        .toSet()

/** The answer of `/.well-known/nodeinfo`: one link per schema version the server serves. */
@Serializable
internal data class NodeInfoLinks(
    /** The links. */
    val links: List<Link>,
) {
    /** One schema link. */
    @Serializable
    data class Link(
        /** The schema URI, e.g. `http://nodeinfo.diaspora.software/ns/schema/2.1`. */
        val rel: String,
        /** Where that document lives. */
        val href: String,
    )

    /** The href of the newest 2.x schema linked, or null when there is none. */
    val newest2x: String?
        get() =
            links
                .filter { NODEINFO_2X.matches(it.rel) }
                .maxByOrNull { it.minorVersion }
                ?.href
}

/** The minor version of a 2.x schema link; only called on links that match [NODEINFO_2X]. */
private val NodeInfoLinks.Link.minorVersion: Int
    get() = rel.substringAfterLast('.').toInt()

/** The `rel` of a NodeInfo 2.x schema link; group 1 is the minor version. */
private val NODEINFO_2X = Regex("""https?://nodeinfo\.diaspora\.software/ns/schema/2\.(\d+)""")
