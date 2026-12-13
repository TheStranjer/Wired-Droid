package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.ConfigField

/** The description of each of [fields] that these entries describe. */
internal fun List<DescriptionEntity>.describe(fields: Map<ConfigField, WireField>): Map<ConfigField, String> =
    fields.entries
        .mapNotNull { (field, wire) -> descriptionOf(wire)?.let { field to it } }
        .toMap()

/** The text describing the field at [wire], or null when there is none or it is blank. */
private fun List<DescriptionEntity>.descriptionOf(wire: WireField): String? {
    val top = firstOrNull { it.group?.bare() == wire.group.bare() && it.key?.bare() == wire.key.bare() }
    val found =
        wire.path.fold(top) { entry, name ->
            entry?.run { children.firstOrNull { it.key?.bare() == name } }
        }
    return found?.description?.takeIf { it.isNotBlank() }
}
