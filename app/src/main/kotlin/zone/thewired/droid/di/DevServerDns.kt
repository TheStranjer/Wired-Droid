package zone.thewired.droid.di

import okhttp3.Dns
import java.net.InetAddress

/**
 * Resolves every `*.test` host name to one development machine, so debug
 * builds reach test servers running on it; every other host goes to [fallback].
 *
 * A blank [address] switches the override off, which is what release builds
 * get.
 */
internal class DevServerDns(
    private val address: String,
    private val fallback: Dns = Dns.SYSTEM,
) : Dns {
    /** Returns [address] for `*.test` hosts when it is set, else asks [fallback]. */
    override fun lookup(hostname: String): List<InetAddress> =
        if (address.isNotBlank() && hostname.endsWith(DEV_SUFFIX, ignoreCase = true)) {
            listOf(InetAddress.getByName(address))
        } else {
            fallback.lookup(hostname)
        }

    private companion object {
        /** The reserved top-level domain local test servers live under. */
        const val DEV_SUFFIX = ".test"
    }
}
