package zone.thewired.droid.core.update

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

/** The tag the breadcrumbs of the coordinator are written under. */
private const val TAG = "UpdateCoordinator"

/** How long an automatic check waits after the last one, successful or not. */
private val CHECK_INTERVAL = 24.hours

/**
 * Decides when to ask GitHub for the latest release and which release to offer,
 * and installs that release when asked to.
 * The app calls [onForeground] each time it comes to the front; Settings calls [checkNow].
 */
@Singleton
public class UpdateCoordinator
    @Inject
    constructor(
        private val settings: AppSettingsRepository,
        private val lookup: ReleaseLookup,
        private val environment: UpdateEnvironment,
        private val clock: Clock,
        @param:ApplicationScope private val scope: CoroutineScope,
        private val log: LogSink,
        installation: UpdateInstallation,
    ) {
        /** What [status] holds, to change it. */
        private val statusState =
            MutableStateFlow<UpdateStatus>(
                environment.blocker()?.let { UpdateStatus.Off(it) } ?: UpdateStatus.Idle,
            )

        /** What [offer] holds, to change it. */
        private val offerState = MutableStateFlow<LatestRelease?>(null)

        /** Where the updater stands. */
        public val status: StateFlow<UpdateStatus> = statusState.asStateFlow()

        /** The release to prompt the reader about, or null when there is none to offer now. */
        public val offer: StateFlow<LatestRelease?> = offerState.asStateFlow()

        /** Downloads and installs a release, moving [status] as it goes. */
        private val installRun = InstallRun(installation = installation, status = statusState, log = log)

        init {
            scope.launch { installRun.listen() }
        }

        /** Checks for a newer release when the switch is on and the last check was 24 hours ago or more. */
        public fun onForeground() {
            scope.launch {
                val current = settings.settings.first()
                val skipReason = skipReason(current)
                if (skipReason == null) {
                    check(isManual = false)
                } else {
                    crumb("not checked: $skipReason")
                }
            }
        }

        /** Checks for a newer release now, whatever the switch and the time of the last check say. */
        public fun checkNow() {
            scope.launch { check(isManual = true) }
        }

        /** Stops offering the current release for now; the status keeps showing it. */
        public fun later() {
            crumb("offer postponed")
            offerState.value = null
        }

        /** Never offers the current release again by the daily check. */
        public fun skip() {
            val release = offerState.value
            offerState.value = null
            if (release != null) {
                crumb("skipping ${release.version.code}")
                scope.launch { settings.update { it.copy(skippedUpdateCode = release.version.code) } }
            }
        }

        /** Downloads and installs the available release; does nothing unless [status] is Available. */
        public fun install() {
            val before = statusState.value
            if (before is UpdateStatus.Available &&
                statusState.compareAndSet(
                    expect = before,
                    update = UpdateStatus.Downloading(release = before.release, bytesRead = 0),
                )
            ) {
                crumb("install requested (${before.release.version.name})")
                offerState.value = null
                scope.launch { installRun.install(before.release) }
            } else {
                crumb("install ignored: $before")
            }
        }

        /** Why an automatic check must not run now, or null when it may. */
        private fun skipReason(current: AppSettings): String? {
            val age = current.lastUpdateCheckMillis?.let { (clock.now().toEpochMilliseconds() - it).milliseconds }
            return when {
                statusState.value is UpdateStatus.Off -> "off"
                !current.isUpdateCheckEnabled -> "switched off"
                age != null && age < CHECK_INTERVAL -> "last check ${age.inWholeHours}h ago"
                else -> null
            }
        }

        /** Runs one check, unless the updater is off, already checking or installing. */
        private suspend fun check(isManual: Boolean) {
            val before = statusState.value
            if (before.isCheckBlocked()) {
                crumb("check ignored: $before")
            } else if (statusState.compareAndSet(expect = before, update = UpdateStatus.Checking)) {
                crumb("check requested (${if (isManual) "manual" else "automatic"})")
                val now = clock.now().toEpochMilliseconds()
                settings.update { it.copy(lastUpdateCheckMillis = now) }
                apply(result = lookup.latest(), isManual = isManual)
            }
        }

        /** Moves the status, and the offer when it is due, to match [result]. */
        private suspend fun apply(
            result: ReleaseLookupResult,
            isManual: Boolean,
        ) {
            when (result) {
                is ReleaseLookupResult.Failed -> {
                    crumb("check failed: ${result.reason}")
                    statusState.value = UpdateStatus.CheckFailed(result.reason)
                }

                is ReleaseLookupResult.Found -> {
                    applyFound(release = result.release, isManual = isManual)
                }
            }
        }

        /** Moves the status, and the offer when it is due, to match the [release] that was found. */
        private suspend fun applyFound(
            release: LatestRelease,
            isManual: Boolean,
        ) {
            val latest = release.version
            val installed = environment.versionCode
            if (latest.code > installed) {
                val skipped = settings.settings.first().skippedUpdateCode
                val isSkipped = !isManual && latest.code == skipped
                val outcome = if (isSkipped) "skipped by the reader" else "offering"
                crumb("latest is ${latest.name} (${latest.code}), installed $installed: $outcome")
                statusState.value = UpdateStatus.Available(release)
                if (!isSkipped) offerState.value = release
            } else {
                crumb("latest is ${latest.name} (${latest.code}), installed $installed: up to date")
                statusState.value = UpdateStatus.UpToDate
            }
        }

        /** Writes [message] to the log at debug level. */
        private fun crumb(message: String) {
            log.log(level = LogLevel.Debug, tag = TAG, message = message)
        }
    }
