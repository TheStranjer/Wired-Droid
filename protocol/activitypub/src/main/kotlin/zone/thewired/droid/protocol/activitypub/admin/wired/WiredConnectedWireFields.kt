package zone.thewired.droid.protocol.activitypub.admin.wired

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.ConnectedConfigField
import zone.thewired.droid.protocol.activitypub.admin.pleroma.WireField

/** The Connected modes, each kept as the plain string of its name. */
private val MODE_OPTIONS: Map<String, ConfigValue> =
    listOf("off", "passive", "crawl").associateWith { ConfigValue.Text(text = it) }

/** Where WiredBE keeps the Connected settings. */
internal val WIRED_CONNECTED_WIRE_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        ConnectedConfigField.Mode to connected(name = "mode").copy(options = MODE_OPTIONS),
        ConnectedConfigField.TextEmbeddings to connected(name = "text_embeddings"),
        ConnectedConfigField.ImageEmbeddings to connected(name = "image_embeddings"),
        ConnectedConfigField.LearnedRanking to connected(name = "learned_ranking"),
    )

/** The Connected setting [name], under `:wired` / `:connected`. */
private fun connected(name: String): WireField = WireField(group = ":wired", key = ":connected", path = listOf(name))
