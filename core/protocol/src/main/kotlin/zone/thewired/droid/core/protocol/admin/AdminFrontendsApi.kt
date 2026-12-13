package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.session.Outcome

/** The web frontends the server can install and serve, for admins. */
public interface AdminFrontendsApi {
    /** Every frontend the server knows, installed or not. */
    public suspend fun frontends(): Outcome<List<AdminFrontend>>

    /** Installs [ref] (null: the frontend's default) of the frontend [name]; answers the frontends as they now are. */
    public suspend fun install(
        name: String,
        ref: String?,
    ): Outcome<List<AdminFrontend>>

    /** Makes [ref] of the frontend [name] the one the server serves. */
    public suspend fun makePrimary(
        name: String,
        ref: String,
    ): Outcome<Unit>
}
