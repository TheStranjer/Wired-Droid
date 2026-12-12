package zone.thewired.droid.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.datastore.ListenAgeUnit
import zone.thewired.droid.core.datastore.TextScale
import zone.thewired.droid.core.logging.LogBuffer
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.push.PushStatus
import zone.thewired.droid.core.push.PushSwitch
import zone.thewired.droid.core.update.UpdateCoordinator
import zone.thewired.droid.core.update.UpdateStatus
import java.io.OutputStream
import javax.inject.Inject
import kotlin.time.Clock

/** Holds the app settings the settings screen edits and builds the diagnostics text it saves or shares. */
@HiltViewModel
public class SettingsViewModel
    @Inject
    constructor(
        /** Where the settings are kept; internal for the functions beside this class. */
        internal val repository: AppSettingsRepository,
        private val logBuffer: LogBuffer,
        private val accounts: AccountRepository,
        private val deviceInfo: DeviceInfo,
        private val push: PushSwitch,
        /** Tells the time, for the log file's name. */
        private val clock: Clock,
        /** Checks for and installs the app's own updates; internal for the functions beside this class. */
        internal val updates: UpdateCoordinator,
    ) : ViewModel() {
        /** Where [shareLogs] and [saveLogs] queue their events until the screen collects them. */
        private val eventChannel = Channel<SettingsEvent>(Channel.BUFFERED)

        /** The settings as stored; the defaults until the first read. */
        public val settings: StateFlow<AppSettings> =
            repository.settings.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
                initialValue = AppSettings(),
            )

        /** What the screen should do once, such as sharing the diagnostics; each event arrives once. */
        public val events: Flow<SettingsEvent> = eventChannel.receiveAsFlow()

        /** Where push stands, for the status line. */
        public val pushStatus: StateFlow<PushStatus> = push.status

        /** Where the app's own updates stand, for the updates section. */
        public val updateStatus: StateFlow<UpdateStatus> = updates.status

        /** Applies the theme whose lowercase name is [id]. */
        public fun selectTheme(id: String) {
            viewModelScope.update(repository = repository) { it.copy(themeId = id) }
        }

        /** Shows or hides avatars. */
        public fun setAvatarsShown(isShown: Boolean) {
            viewModelScope.update(repository = repository) { it.copy(areAvatarsShown = isShown) }
        }

        /** Shows or hides media previews. */
        public fun setMediaShown(isShown: Boolean) {
            viewModelScope.update(repository = repository) { it.copy(isMediaShown = isShown) }
        }

        /** Shows or hides post authors' latest listens on their posts. */
        public fun setListensShown(isShown: Boolean) {
            viewModelScope.update(repository = repository) { it.copy(areListensShown = isShown) }
        }

        /** Shows or hides which app a listen was played in. */
        public fun setListenSourceShown(isShown: Boolean) {
            viewModelScope.update(repository = repository) { it.copy(isListenSourceShown = isShown) }
        }

        /** Hides listens older than [amount] [unit]s; the amount is kept between 1 and 99. */
        public fun setListenMaxAge(
            amount: Int,
            unit: ListenAgeUnit,
        ) {
            val kept = amount.coerceIn(minimumValue = MIN_LISTEN_MAX_AGE, maximumValue = MAX_LISTEN_MAX_AGE)
            viewModelScope.update(repository = repository) {
                it.copy(listenMaxAgeAmount = kept, listenMaxAgeUnit = unit)
            }
        }

        /** Turns push on or off. */
        public fun setPushEnabled(isEnabled: Boolean) {
            viewModelScope.launch { if (isEnabled) push.enable() else push.disable() }
        }

        /** Builds the diagnostics text and asks the screen to share it as a file. */
        public fun shareLogs() {
            viewModelScope.launch {
                val event = SettingsEvent.ShareLogs(text = diagnosticsText(), fileName = logFileName(clock.now()))
                eventChannel.send(event)
            }
        }

        /** Asks the screen where to save the diagnostics. */
        public fun saveLogs() {
            viewModelScope.launch {
                eventChannel.send(SettingsEvent.PickLogFile(fileName = logFileName(clock.now())))
            }
        }

        /** Writes the diagnostics text to [out] as UTF-8 and closes it. */
        public suspend fun writeLogs(out: OutputStream) {
            val text = diagnosticsText()
            out.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
            logBuffer.log(level = LogLevel.Info, tag = "settings", message = "logs saved")
        }

        /**
         * The text a person shares with a bug report: a header naming the app, the device and each
         * account with its capabilities, then the app's recent log with its secrets removed.
         */
        public suspend fun diagnosticsText(): String =
            logBuffer.export(header = diagnosticsHeader(device = deviceInfo, accounts = accounts.accounts.first()))

        private companion object {
            /** How long the settings stay hot after the last collector leaves, so a rotation does not reload them. */
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }

/** Turns push on when the person granted the notification permission; a refusal leaves it off. */
public fun SettingsViewModel.onNotificationPermission(isGranted: Boolean) {
    if (isGranted) setPushEnabled(true)
}

/** Turns the daily check for updates on or off. */
public fun SettingsViewModel.setUpdateCheckEnabled(isEnabled: Boolean) {
    viewModelScope.update(repository = repository) { it.copy(isUpdateCheckEnabled = isEnabled) }
}

/** Sets the app's own text size to [percent], rounded to a step and kept in range. */
public fun SettingsViewModel.setTextScalePercent(percent: Int) {
    viewModelScope.update(repository = repository) { it.copy(textScalePercent = TextScale.clamp(percent)) }
}

/** Checks for a newer release now. */
public fun SettingsViewModel.checkForUpdates() {
    updates.checkNow()
}

/** Downloads and installs the release that is out; does nothing when there is none. */
public fun SettingsViewModel.installUpdate() {
    updates.install()
}

/** Applies [transform] to the settings stored in [repository], in this scope. */
internal fun CoroutineScope.update(
    repository: AppSettingsRepository,
    transform: (AppSettings) -> AppSettings,
) {
    launch { repository.update(transform) }
}
