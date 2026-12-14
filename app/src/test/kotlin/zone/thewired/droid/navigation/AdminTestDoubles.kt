package zone.thewired.droid.navigation

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import zone.thewired.droid.TestDoubles
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.signin.SignInFlow
import zone.thewired.droid.feature.admin.AdminAccessViewModel
import zone.thewired.droid.feature.admin.announcements.AnnouncementEditorViewModel
import zone.thewired.droid.feature.admin.announcements.AnnouncementsViewModel
import zone.thewired.droid.feature.admin.config.ConfigViewModel
import zone.thewired.droid.feature.admin.connected.ConnectedStatusViewModel
import zone.thewired.droid.feature.admin.emoji.AdminFileReader
import zone.thewired.droid.feature.admin.emoji.EmojiPackViewModel
import zone.thewired.droid.feature.admin.emoji.EmojiPacksViewModel
import zone.thewired.droid.feature.admin.emoji.EmojiRemoteViewModel
import zone.thewired.droid.feature.admin.frontends.FrontendsViewModel
import zone.thewired.droid.feature.admin.log.ModerationLogViewModel
import zone.thewired.droid.feature.admin.relays.RelaysViewModel
import zone.thewired.droid.feature.admin.reports.ReportViewModel
import zone.thewired.droid.feature.admin.reports.ReportsViewModel
import zone.thewired.droid.feature.admin.stats.StatsViewModel
import zone.thewired.droid.feature.admin.users.UserViewModel
import zone.thewired.droid.feature.admin.users.UsersViewModel
import zone.thewired.droid.navigation.entries.AdminFactories
import zone.thewired.droid.signin.SignInTestDoubles
import java.time.ZoneId
import kotlin.time.Clock
import kotlin.time.Instant

/** A clock stopped at a known moment, so the stats period is fixed. */
private val FIXED_CLOCK: Clock =
    object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-12T12:00:00Z")
    }

/** View model factories of the admin screens over fakes, for navigation tests. */
internal object AdminTestDoubles {
    /** A reader that reads nothing; the navigation tests pick no files. */
    private val FILE_READER = AdminFileReader { null }

    /**
     * The admin home's factory, whose view model reads [accounts], signs in through [flow] and logs to [log]. With
     * no accounts, as by default, the home offers no admin sign-in.
     */
    fun home(
        log: LogSink,
        accounts: List<StoredAccount> = emptyList(),
        flow: SignInFlow = SignInTestDoubles.RecordingFlow(),
    ): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                AdminAccessViewModel(
                    accounts = TestDoubles.FakeAccountRepository(accounts),
                    coordinator = SignInTestDoubles.coordinator(flow = flow, hasPending = false),
                    log = log,
                )
            }
        }

    /** Factories whose view models read [session] and log to [log]. */
    fun factories(
        session: AccountSession,
        log: LogSink,
    ): AdminFactories =
        AdminFactories(
            home = home(log),
            reports =
                viewModelFactory {
                    initializer {
                        ReportsViewModel(
                            account = session.account.storageKey,
                            sessions = SessionProvider { session },
                            log = log,
                        )
                    }
                },
            report =
                viewModelFactory {
                    initializer {
                        ReportViewModel(
                            account = session.account.storageKey,
                            reportId = "1",
                            sessions = SessionProvider { session },
                            log = log,
                        )
                    }
                },
            users =
                viewModelFactory {
                    initializer {
                        UsersViewModel(
                            account = session.account.storageKey,
                            sessions = SessionProvider { session },
                            log = log,
                        )
                    }
                },
            user =
                viewModelFactory {
                    initializer {
                        UserViewModel(
                            account = session.account.storageKey,
                            userId = "2",
                            sessions = SessionProvider { session },
                            log = log,
                        )
                    }
                },
            config = config(session, log),
            emojiPacks = emojiPacks(session, log),
            emojiPack = emojiPack(session, log),
            emojiRemote = emojiRemote(session, log),
            announcements = announcements(session, log),
            announcement = announcement(session, log),
            frontends = frontends(session, log),
            relays = relays(session, log),
            stats = stats(session, log),
            moderationLog = moderationLog(session, log),
            connected = connected(session, log),
        )

    /** The Connected status screen's factory, whose view model reads [session] and logs to [log]. */
    private fun connected(
        session: AccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                ConnectedStatusViewModel(
                    account = session.account.storageKey,
                    sessions = SessionProvider { session },
                    log = log,
                )
            }
        }

    /** The moderation log screen's factory, whose view model reads [session] and logs to [log]. */
    private fun moderationLog(
        session: AccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                ModerationLogViewModel(
                    account = session.account.storageKey,
                    sessions = SessionProvider { session },
                    log = log,
                )
            }
        }

    /** The stats screen's factory, whose view model reads [session] and logs to [log]. */
    private fun stats(
        session: AccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                StatsViewModel(
                    account = session.account.storageKey,
                    sessions = SessionProvider { session },
                    clock = FIXED_CLOCK,
                    log = log,
                )
            }
        }

    /** The relays screen's factory, whose view model reads [session] and logs to [log]. */
    private fun relays(
        session: AccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                RelaysViewModel(
                    account = session.account.storageKey,
                    sessions = SessionProvider { session },
                    log = log,
                )
            }
        }

    /** The frontends screen's factory, whose view model reads [session] and logs to [log]. */
    private fun frontends(
        session: AccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                FrontendsViewModel(
                    account = session.account.storageKey,
                    sessions = SessionProvider { session },
                    log = log,
                )
            }
        }

    /** The announcements list's factory, whose view model reads [session] and logs to [log]. */
    private fun announcements(
        session: AccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                AnnouncementsViewModel(
                    account = session.account.storageKey,
                    sessions = SessionProvider { session },
                    log = log,
                )
            }
        }

    /**
     * The factory of the editor of [announcementId] (null: a new announcement), whose view model reads [session]
     * and logs to [log].
     */
    fun announcement(
        session: AccountSession,
        log: LogSink,
        announcementId: String? = null,
    ): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                AnnouncementEditorViewModel(
                    account = session.account.storageKey,
                    announcementId = announcementId,
                    sessions = SessionProvider { session },
                    zone = ZoneId.of("UTC"),
                    log = log,
                )
            }
        }

    /** The emoji packs list's factory, whose view model reads [session] and logs to [log]. */
    private fun emojiPacks(
        session: AccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                EmojiPacksViewModel(
                    account = session.account.storageKey,
                    sessions = SessionProvider { session },
                    log = log,
                )
            }
        }

    /** The factory of the pack "blobs", whose view model reads [session] and logs to [log]. */
    private fun emojiPack(
        session: AccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                EmojiPackViewModel(
                    account = session.account.storageKey,
                    packName = "blobs",
                    sessions = SessionProvider { session },
                    reader = FILE_READER,
                    log = log,
                )
            }
        }

    /** The get-packs screen's factory, whose view model reads [session] and logs to [log]. */
    private fun emojiRemote(
        session: AccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                EmojiRemoteViewModel(
                    account = session.account.storageKey,
                    sessions = SessionProvider { session },
                    reader = FILE_READER,
                    log = log,
                )
            }
        }

    /** The config screen's factory, whose view model reads [session] and logs to [log]. */
    private fun config(
        session: AccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                ConfigViewModel(
                    account = session.account.storageKey,
                    sessions = SessionProvider { session },
                    log = log,
                )
            }
        }
}
