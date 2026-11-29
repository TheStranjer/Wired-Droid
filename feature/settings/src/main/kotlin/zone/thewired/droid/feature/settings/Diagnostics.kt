package zone.thewired.droid.feature.settings

import zone.thewired.droid.core.data.StoredAccount

/**
 * The lines that head a shared log: the app and the device, then one line per account.
 * They are data for a person reading a bug report, not translatable sentences.
 */
internal fun diagnosticsHeader(
    device: DeviceInfo,
    accounts: List<StoredAccount>,
): String = (listOf(deviceLine(device)) + accounts.map(::accountLine)).joinToString(separator = "\n")

/** `Wired Droid <appVersion> · Android <androidVersion> · <device>`. */
private fun deviceLine(device: DeviceInfo): String =
    "Wired Droid ${device.appVersion} · Android ${device.androidVersion} · ${device.device}"

/** `<handle> · capabilities: <comma-separated capability names>`. */
private fun accountLine(account: StoredAccount): String {
    val capabilities = account.capabilities.features.joinToString(separator = ", ") { it.name }
    val handle = account.handle.toString()
    return "$handle · capabilities: $capabilities"
}
