package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** A destination of the admin panel, for one account. */
sealed interface AdminDestination : NavKey {
    /** The `storageKey` of the account whose server is administered. */
    val account: String
}

/** The admin panel's home, for the account whose `storageKey` is [account]. */
@Serializable
data class AdminHome(
    /** The `storageKey` of the account whose server is administered. */
    override val account: String,
) : AdminDestination
