package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminConfigApi
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.session.Outcome

/** The session's config API: every call goes to the server's family. */
internal class ActivityPubAdminConfig(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminConfigApi {
    /** Reads the family's config. */
    override suspend fun config(): Outcome<AdminConfigSnapshot> = families.call { it.config.config() }

    /** Reads the family's help texts. */
    override suspend fun descriptions(): Outcome<Map<ConfigField, String>> = families.call { it.config.descriptions() }

    /** Stores values through the family. */
    override suspend fun save(values: Map<ConfigField, ConfigValue>): Outcome<AdminConfigSnapshot> =
        families.call { it.config.save(values) }

    /** Resets fields through the family. */
    override suspend fun reset(fields: Set<ConfigField>): Outcome<AdminConfigSnapshot> =
        families.call { it.config.reset(fields) }

    /** Asks the family whether a restart is due. */
    override suspend fun needsReboot(): Outcome<Boolean> = families.call { it.config.needsReboot() }

    /** Restarts the server through the family. */
    override suspend fun restart(): Outcome<Unit> = families.call { it.config.restart() }
}
