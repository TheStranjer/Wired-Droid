package zone.thewired.droid.feature.settings

import kotlinx.coroutines.flow.MutableStateFlow
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.push.PushStatus
import zone.thewired.droid.core.push.PushSwitch

/** Shared fakes and sample values of this module's tests. */
internal object SettingsTestDoubles {
    /** A device as the diagnostics header describes it. */
    val device = DeviceInfo(appVersion = "0.1.0", androidVersion = "15", device = "Google Pixel 9")

    /** An account on `example.social` with the server id [id] and [features]. */
    fun account(
        id: String,
        features: Set<Capability> = emptySet(),
    ): StoredAccount =
        StoredAccount(
            key = AccountKey(ProtocolId("proto"), ServerAddress("example.social"), id),
            handle = Handle("user$id", "example.social"),
            displayName = "User $id",
            avatarUrl = null,
            capabilities = Capabilities(features),
            limits = ServerLimits.DEFAULT,
        )

    /** An account repository held in memory; only its account list matters to the settings. */
    class FakeAccountRepository(
        initial: List<StoredAccount> = emptyList(),
    ) : AccountRepository {
        override val accounts = MutableStateFlow(initial)
        override val activeAccount = MutableStateFlow(initial.firstOrNull())

        override suspend fun add(
            account: StoredAccount,
            token: String,
        ) {
            accounts.value = accounts.value + account
        }

        override suspend fun remove(key: AccountKey) {
            accounts.value = accounts.value.filterNot { it.key == key }
        }

        override suspend fun setActive(key: AccountKey) {
            activeAccount.value = accounts.value.firstOrNull { it.key == key }
        }
    }

    /** A push switch that records what was asked and whose status a test sets. */
    class FakePushSwitch : PushSwitch {
        override val status = MutableStateFlow<PushStatus>(PushStatus.Off)
        val calls = mutableListOf<String>()

        override suspend fun enable() {
            calls += "enable"
            status.value = PushStatus.On
        }

        override suspend fun disable() {
            calls += "disable"
            status.value = PushStatus.Off
        }
    }

    /** An app settings repository held in memory. */
    class FakeSettingsRepository(
        initial: AppSettings = AppSettings(),
    ) : AppSettingsRepository {
        val current = MutableStateFlow(initial)
        override val settings = current

        override suspend fun update(transform: (AppSettings) -> AppSettings) {
            current.value = transform(current.value)
        }
    }
}
