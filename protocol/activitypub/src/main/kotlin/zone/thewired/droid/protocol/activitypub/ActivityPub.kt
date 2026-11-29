package zone.thewired.droid.protocol.activitypub

import zone.thewired.droid.core.model.ProtocolId

/** Constants of the ActivityPub protocol module. */
public object ActivityPub {
    /** This protocol's id in the [zone.thewired.droid.core.protocol.ProtocolRegistry]. */
    public val ID: ProtocolId = ProtocolId("activitypub")
}
