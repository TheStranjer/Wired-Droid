package zone.thewired.droid.core.protocol.admin

/** The settings of the other tab: static files, the profile directory, account backups and staff privileges. */
public enum class OtherConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** The folder of the server's static files. */
    StaticDir(ConfigKind.Text),

    /** Whether the server lists its profiles in a directory. */
    ProfileDirectory(ConfigKind.Flag),

    /** Whether closing a report strips the posts it holds. */
    ReportStripStatus(ConfigKind.Flag),

    /** How many days an account backup is kept. */
    BackupPurgeDays(ConfigKind.Whole),

    /** How many days must pass between two backups of an account. */
    BackupLimitDays(ConfigKind.Whole),

    /** The folder account backups are written in. */
    BackupDir(ConfigKind.Text),

    /** How many entries a backup reads at a time. */
    BackupChunkSize(ConfigKind.Whole),

    /** How many seconds a backup may take. */
    BackupTimeout(ConfigKind.Whole),

    /** What admins may do. */
    AdminPrivileges(ConfigKind.Choices),

    /** What moderators may do. */
    ModeratorPrivileges(ConfigKind.Choices),
}
