package zone.thewired.droid.feature.admin.relays

import zone.thewired.droid.core.protocol.admin.AdminRelay
import zone.thewired.droid.core.testing.AdminSamples

/** What the relays tests share. */
internal object RelaysFixtures {
    /** A relay that accepted. */
    val accepted: AdminRelay = AdminSamples.relay()

    /** A relay that has not answered yet. */
    val pending: AdminRelay = AdminSamples.relay(actor = "https://pending.example/relay", isFollowedBack = false)

    /** Both, as a server would list them. */
    val relays: List<AdminRelay> = listOf(accepted, pending)
}
