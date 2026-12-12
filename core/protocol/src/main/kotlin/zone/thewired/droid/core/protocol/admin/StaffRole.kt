package zone.thewired.droid.core.protocol.admin

/** What the signed-in account may do as staff on its server; empty for an ordinary account. */
public data class StaffRole(
    /** The permissions the account holds. */
    val permissions: Set<StaffPermission>,
) {
    /** Constants. */
    public companion object {
        /** An ordinary account: no staff permissions. */
        public val NONE: StaffRole = StaffRole(emptySet())

        /** An administrator: every permission. */
        public val ALL: StaffRole = StaffRole(StaffPermission.entries.toSet())
    }
}

/** Whether the role holds [permission]. */
public fun StaffRole.has(permission: StaffPermission): Boolean = permission in permissions

/** Whether the account is staff at all. */
public val StaffRole.isStaff: Boolean
    get() = permissions.isNotEmpty()
