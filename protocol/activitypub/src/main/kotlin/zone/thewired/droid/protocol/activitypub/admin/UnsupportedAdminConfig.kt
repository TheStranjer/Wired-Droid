package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminConfigApi
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The config API of a family without one: every call is unsupported. */
internal object UnsupportedAdminConfig : AdminConfigApi {
    /** Unsupported: the server has no config API. */
    override suspend fun config(): Outcome<AdminConfigSnapshot> = UNSUPPORTED

    /** Unsupported: the server has no config API. */
    override suspend fun descriptions(): Outcome<Map<ConfigField, String>> = UNSUPPORTED

    /** Unsupported: the server has no config API. */
    override suspend fun save(values: Map<ConfigField, ConfigValue>): Outcome<AdminConfigSnapshot> = UNSUPPORTED

    /** Unsupported: the server has no config API. */
    override suspend fun reset(fields: Set<ConfigField>): Outcome<AdminConfigSnapshot> = UNSUPPORTED

    /** Unsupported: the server has no config API. */
    override suspend fun needsReboot(): Outcome<Boolean> = UNSUPPORTED

    /** Unsupported: the server has no config API. */
    override suspend fun restart(): Outcome<Unit> = UNSUPPORTED
}
