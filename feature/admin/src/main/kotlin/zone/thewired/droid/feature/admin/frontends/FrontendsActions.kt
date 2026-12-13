package zone.thewired.droid.feature.admin.frontends

import zone.thewired.droid.core.protocol.admin.AdminFrontend

/** What the frontends screen can ask for. */
public data class FrontendsActions(
    /** Leaves the screen. */
    val onBack: () -> Unit,
    /** Loads the frontends again. */
    val onRetry: () -> Unit,
    /** Installs this frontend at its default version. */
    val onInstall: (AdminFrontend) -> Unit,
    /** Makes this installed frontend the default. */
    val onMakeDefault: (AdminFrontend) -> Unit,
    /** Forgets the notice and the error. */
    val onDismiss: () -> Unit,
)
