package zone.thewired.droid.core.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.core.content.IntentCompat
import zone.thewired.droid.core.logging.LogLevel

/** The tag the breadcrumbs of the receiver are written under. */
private const val TAG = "InstallResultReceiver"

/** Hears from the system how an update install is going. */
public class InstallResultReceiver : BroadcastReceiver() {
    /** Asks the reader to confirm when the system wants that, and otherwise passes the outcome on. */
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                confirm(context = context, intent = intent)
            }

            PackageInstaller.STATUS_SUCCESS -> {
                InstallResults.post(InstallOutcome.Installed)
            }

            else -> {
                val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                InstallResults.post(InstallOutcome.Failed(message))
            }
        }
    }

    /** Shows the system's confirmation dialog that [intent] carries. */
    private fun confirm(
        context: Context,
        intent: Intent,
    ) {
        InstallResults.log.log(
            level = LogLevel.Debug,
            tag = TAG,
            message = "installer answered: pending user action",
        )
        val confirmation = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
        if (confirmation == null) {
            // Without the dialog the install can never end, so say it failed.
            InstallResults.post(InstallOutcome.Failed("no confirmation to show"))
        } else {
            context.startActivity(confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
