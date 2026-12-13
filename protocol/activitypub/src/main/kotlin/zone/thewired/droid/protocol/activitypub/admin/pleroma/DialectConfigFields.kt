package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.ConfigField

/**
 * Where the dialect keeps each config field the app knows. Each admin config tab ticket adds its own table
 * (`INSTANCE_WIRE_FIELDS`, …) here with `+`; a field the server does not answer is simply missing from its snapshot.
 */
internal val DIALECT_CONFIG_FIELDS: Map<ConfigField, WireField> =
    INSTANCE_WIRE_FIELDS + AUTH_WIRE_FIELDS + MEDIA_WIRE_FIELDS + FEDERATION_WIRE_FIELDS + SERVICE_WIRE_FIELDS +
        POOL_WIRE_FIELDS
