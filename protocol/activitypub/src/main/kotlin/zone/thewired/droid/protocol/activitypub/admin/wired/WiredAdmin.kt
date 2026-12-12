package zone.thewired.droid.protocol.activitypub.admin.wired

import zone.thewired.droid.protocol.activitypub.admin.FamilyAdmin
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdmin

/** Wired's admin API: the Pleroma dialect's, plus what only Wired has (added by later areas as overrides). */
internal class WiredAdmin(
    /** The Pleroma-dialect admin API underneath. */
    pleroma: PleromaAdmin,
) : FamilyAdmin by pleroma
