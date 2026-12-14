package zone.thewired.droid.protocol.activitypub.admin.wired

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.protocol.activitypub.admin.pleroma.DIALECT_CONFIG_FIELDS
import zone.thewired.droid.protocol.activitypub.admin.pleroma.DialectConfigCodec
import zone.thewired.droid.protocol.activitypub.admin.pleroma.WireField

/** The codec of WiredBE: keyword entries stay wrapped, any other tuple is a plain array. */
internal val WIRED_CONFIG_CODEC: DialectConfigCodec = DialectConfigCodec(isTupleWrapped = false)

/**
 * Fields only WiredBE has, or that it spells differently from the dialect (its MRF policy and action names have no
 * module prefix or colon). Tab tickets add theirs with `+`; an entry here replaces the dialect's for the same field.
 */
internal val WIRED_ONLY_CONFIG_FIELDS: Map<ConfigField, WireField> =
    WIRED_AUTH_WIRE_FIELDS + WIRED_MRF_WIRE_FIELDS + WIRED_CRAWL_WIRE_FIELDS + WIRED_CONNECTED_WIRE_FIELDS

/** Where WiredBE keeps each config field the app knows. */
internal val WIRED_CONFIG_FIELDS: Map<ConfigField, WireField> = DIALECT_CONFIG_FIELDS + WIRED_ONLY_CONFIG_FIELDS
