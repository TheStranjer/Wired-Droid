package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.session.Outcome

/** A server's database-backed config, for admins. */
public interface AdminConfigApi {
    /** The current config; `Failure(Unsupported(Capability.AdminConfig))` when the server keeps it in a file. */
    public suspend fun config(): Outcome<AdminConfigSnapshot>

    /** The server's own help text per field, for the fields it describes. */
    public suspend fun descriptions(): Outcome<Map<ConfigField, String>>

    /** Stores [values] and answers the config as it is afterwards. */
    public suspend fun save(values: Map<ConfigField, ConfigValue>): Outcome<AdminConfigSnapshot>

    /** Drops the stored values of [fields], so the server's defaults apply again, and answers the config afterwards. */
    public suspend fun reset(fields: Set<ConfigField>): Outcome<AdminConfigSnapshot>

    /** Whether a change waits for a restart. */
    public suspend fun needsReboot(): Outcome<Boolean>

    /** Restarts the server so waiting changes take effect. */
    public suspend fun restart(): Outcome<Unit>
}
