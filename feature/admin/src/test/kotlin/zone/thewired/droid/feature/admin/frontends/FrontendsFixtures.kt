package zone.thewired.droid.feature.admin.frontends

import zone.thewired.droid.core.protocol.admin.AdminFrontend
import zone.thewired.droid.core.testing.AdminSamples

/** What the frontends tests share. */
internal object FrontendsFixtures {
    /** An installed frontend. */
    val pleroma: AdminFrontend = AdminSamples.frontend(name = "pleroma-fe", isInstalled = true)

    /** A frontend the server knows but has not installed. */
    val adminFe: AdminFrontend = AdminSamples.frontend(name = "admin-fe", isInstalled = false)

    /** Both, as a server would list them. */
    val frontends: List<AdminFrontend> = listOf(pleroma, adminFe)
}
