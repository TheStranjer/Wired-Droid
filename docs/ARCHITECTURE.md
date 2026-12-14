# Architecture

The numbered decisions behind Wired Droid. Code and tests cite them by number ("decision 5"). A decision changes only by editing it here, in the same change that changes the code; numbers are never reused.

Decisions marked **(planned)** describe design that is not built yet.

## 1. A native Android app in Kotlin and Jetpack Compose

Android only, written in Kotlin with Jetpack Compose and Material 3 components, one Activity. `minSdk` 29 (Android 10); `targetSdk` and `compileSdk` follow the newest stable platform (the exact levels live in `gradle/libs.versions.toml`). No Kotlin Multiplatform yet, but decision 2 keeps the door open: the pure modules would move to KMP with build changes alone.

## 2. Modules, layers and pure Kotlin

The build is split into Gradle modules. Dependencies only flow downward: `app` → `feature/*` → `core/*`, and `app` → `protocol/*` → `core/protocol` → `core/model`. The pure modules (`core/logging`, `core/model`, `core/nowplaying`, `core/protocol`, `core/ranking`, `core/richtext`, `core/testing`, `core/trackinfo` and `protocol/*`) are pure Kotlin/JVM with no Android dependency, so they test fast and could later be shared with other platforms. Library modules use Kotlin's explicit API mode.

All build configuration lives in convention plugins in `build-logic/` (`wired.android.application`, `wired.android.library`, `wired.kotlin.library`, `wired.compose`, `wired.hilt`, `wired.room`, which runs Room's compiler through KSP, and `wired.serialization`). A module's build file only names its plugins, its namespace and its dependencies, so no module can opt out of a check.

## 3. Protocols are adapters

Wired Droid will speak more than one protocol, but adds them one at a time. Each protocol is one module under `protocol/` that implements `ProtocolAdapter` (`core/protocol`): an id (`ProtocolId`) and, for now, `detect(server)`, which reports whether a server speaks the protocol and with what capabilities. `:app` registers every adapter into a Hilt multibinding (`di/ProtocolModule.kt`), and everything else reaches protocols through `ProtocolRegistry`.

Core never names a protocol or a server brand, and features never import a protocol module; the architecture tests enforce both. `docs/ADDING_A_PROTOCOL.md` is the ordered playbook for a new protocol.

The first protocol, `activitypub`, is the fediverse as a client sees it: the Mastodon client API (`/api/v1`, `/api/v2`, OAuth, the streaming WebSocket) plus the Pleroma extensions where a server has them. The app never speaks server-to-server ActivityPub; the server federates. Matrix, later, will likewise be its Client-Server API (through matrix-rust-sdk, never a hand-written E2EE stack).

## 4. One gate, enforced by tools

`scripts/ci.sh` is the only definition of "done", locally and in CI (`.github/workflows/ci.yml` calls it). It runs, and keeps running past failures:

| Check | Tool | Enforces |
|---|---|---|
| Wrapper validation | checksum from services.gradle.org | the committed `gradle-wrapper.jar` is Gradle's own |
| File lengths | `ci.sh` | 400 lines per production Kotlin file, 600 per test, 1000 otherwise |
| Formatting | ktlint (pinned in `mise.toml`) | `ktlint_official` style, 120 columns |
| Static analysis | detekt 2, `allRules`, type resolution, Compose rules | `config/detekt/detekt.yml` |
| Tests | JUnit 4, Robolectric, Roborazzi, Konsist | behaviour, screenshots, architecture |
| Coverage | Kover | 95% lines and 75% bytecode branches overall |
| Diff coverage | `scripts/diff-coverage.py` | every changed production line runs in a test |
| Android Lint | every check, warnings as errors, no baseline | `config/lint/lint.xml` silences only network-dependent checks and one third-party false positive |
| Dependencies | dependency-analysis-gradle-plugin | no unused or mis-scoped dependency |
| Release build | R8 | the minified app still builds |

CI caches Gradle's caches (setup-gradle), the SDK platform and build-tools named in the version catalog, and Robolectric's Android runtime jars; a catalog change starts a fresh cache.

The architecture tests (`architecture/`, Konsist) check: pure modules never import Android; core never imports or names a protocol; features never import a protocol module; protocol modules never import each other; colour literals only in `core/designsystem`; no literal user-facing text; packages match directories; test classes end in `Test`.

Every compiler warning is an error. Suppression annotations, baselines and coverage exclusions for hand-written code are not allowed.

## 5. Capabilities, not brands

Each account carries one `Capabilities` value: the set of `Capability` features its server has (emoji reactions, quotes, editing, chat messages, polls, streaming, grouped notifications, local-only posts, the settings store, the home timeline marker, ...). Screens and commands check capabilities, never a server's software name. Only the protocol module reads the software name: in `protocol/activitypub`, `BackendFamily` identifies Wired, Pleroma, Akkoma and Mastodon (and its forks) from NodeInfo, and `CapabilityMap` turns what the server advertises (Pleroma-dialect `metadata.features`) or its version (Mastodon) into capabilities. Listens (`Scrobbles`) are a capability of Wired and Pleroma only, because Akkoma removed scrobbling. A capability whose endpoint later answers 404/501 is dropped with `Capabilities.without`. This mirrors WiredFE's decision 5. What is stored goes stale as servers upgrade, so `ServerRefresh` (`core/data`) detects each account's server again every 24 hours, and on the first start of a new app version (which may map features the old one did not), and stores the new capabilities and limits; sessions are reopened when their capabilities change.

## 6. Supported servers and minimum versions

Supported: Wired (1.0.0 and later), Pleroma (2.6+), Akkoma (3.10+) and Mastodon (4.2+, including Hometown and glitch-soc). Wired is first-class and will have features the others lack; the others are fully supported within their capabilities. Anything else (Misskey, GoToSocial, ...) is reported as unsupported at sign-in. Versions are read from the start of NodeInfo's `software.version` (`1.0.0 (compatible; Pleroma 2.10.2)` is 1.0.0, `5.0.0-rc.2` is 5.0.0); a version that cannot be read counts as current. The minimums live in `BackendFamily`.

## 7. Accounts and sign-in

Multi-account and multi-server from the first release; the active account is always visible. Sign-in (`feature/signin`, driven by `SignInCoordinator` in `core/data`) is OAuth 2 with PKCE in a Custom Tab, which returns through a redirect scheme equal to the application id, so debug and release builds never answer each other's redirects. The app registers itself with each server and reuses that registration for later sign-ins while the process lives; it is held in memory only (`OAuthSignInFlow` in `protocol/activitypub`), so it does not survive a restart. **(planned)** The registration is kept across restarts, so the app registers with each server only once. A sign-in asks for the standard scopes only, so that a server's web frontend can approve it with an ordinary user's token. The app is still registered with the admin scopes, and staff get them through a separate admin sign-in (`SignInCoordinator.beginAdmin`); each account records whether its token was granted them. A sign-in waiting for the browser is kept encrypted in DataStore, so it survives the process being killed. Tokens, and the client credentials needed to revoke them at sign-out, are encrypted with Tink under an Android Keystore key and kept in DataStore (`EncryptedTokenStore` and `TinkTokenCipher` in `core/datastore`), never in plain preferences or logs.

## 8. Navigation

One Activity, Navigation 3: back stacks of `@Serializable` `NavKey` destinations, shown by `NavDisplay`. Each bottom-bar tab keeps its own back stack, with its screens' state and view models; the display shows Home's screens followed by the selected tab's. The system back gesture pops the shown tab's stack, goes from another tab's first screen to Home, and leaves the app from Home's. Destinations live in `app/navigation/` until feature modules own them.

## 9. Look and feel

Three dark themes from WiredFE's tokens: `wired` (near-black, grey-white, lime; the default), `lain` (rose and hot pink) and `bnet` (black, pale grey, gold). Colours exist only in `core/designsystem/theme` (`Palettes`, `WiredColors`) and reach code through `WiredTheme.colors` and the Material 3 colour scheme built from them. There is no light theme and no dynamic colour. Every text colour clears 4.5:1 against both backgrounds; a test keeps it so.

The hacker style belongs to the chrome: titles, labels, handles, timestamps, counts and buttons use JetBrains Mono (bundled, OFL) and the accent colour, and headings may be drawn as prompts (`PromptHeader`, `> timeline`). Content people read (posts, bios, body text) uses the proportional system face. Effects are opt-in and never flash; system font scaling, TalkBack, 48dp touch targets and edge-to-edge insets always work.

Dialogs, menus and bottom sheets draw in their own windows, which Compose gives the system's density. So they are drawn only through `WiredAlertDialog`, `WiredDropdownMenu` and `WiredModalBottomSheet` (`core/designsystem`), which carry the app's text size into the window. The architecture tests enforce it.

The launcher icon is an adaptive icon: a foreground layer and a monochrome layer for themed icons over the `wired` background colour. The 512px store icon is `fastlane/metadata/android/en-US/images/icon.png`.

## 10. Text and translations

All user-facing text lives in `values/strings.xml` resources; English is the source. Prism (`.github/workflows/prism.yml`) translates changed strings into `es`, `ru`, `ja`, `zh-Hans` and `de` after they land on `master`, writing `values-es/`, `values-b+zh+Hans/` and so on. Nobody hand-edits those files; a hand translation goes in `.prism/exceptions.json`. Strings use positional placeholders and `<plurals>`, and never contain markup. The per-app language setting of Android 13+ works through the generated locale config.

## 11. Networking and data

One Ktor `HttpClient` (OkHttp engine) per process, provided by Hilt; kotlinx.serialization for JSON, decoding leniently (`ignoreUnknownKeys`) because servers add fields. Network and parse failures come back as result values (`Detection.Unsupported`, sealed results), never as exceptions crossing a module boundary. `core/database` holds the Room tables of the timeline cache; the cache only holds what the server does, so a schema change drops and refills it instead of migrating. `core/data` offers it to features as `TimelineCache`: a Paging 3 `RemoteMediator` writes the server's pages into the database and the pager reads the timeline back from it, so saved posts show at once and stay readable without a network. A saved timeline loaded from the top less than five minutes ago is shown as it is; a refresh that reaches the newest saved post adds only what is above it, and otherwise replaces the timeline. Removing an account removes its saved timelines. Beside each saved timeline, `TimelineAnchors` keeps the key of the post at the top of the screen, and the pager opens at that post, or at the newest one when that post is no longer saved. The timeline screen saves the home timeline's place once the reader has stopped scrolling for a second, and scrolls back to it when home opens; where the server keeps a home marker, the place is shared through it (decision 19). Only the home timeline is read through the cache; other timelines page straight from the server. What the phone learns for on-device ranking (the impressions) is not cache: no server holds a copy, so it has its own database file, `device-learning.db` (`DeviceLearningDatabase`), which a cache schema change never touches and whose own schema changes need a real `Migration`. Removing an account deletes its impressions. A reader who chose on-device ranking reads Connected from `DeviceConnectedFeed`, and their dwell and engagement are written to that database and never sent. When the app comes to the front, `DeviceTrainer` deletes impressions older than thirty days and trains a model for each account that chose on-device ranking, at most once a day; the models are kept in a DataStore file. For every reader with a Connected timeline that is not off, the phone also remembers which of its posts were seen (`SeenPosts`), for seven days; they are never sent, sit beside the timeline cache (a schema change drops them too), and removing an account deletes them. A refresh of Connected uses the last 24 hours of them where the server cannot (`learning` readers are served by the server's own log): posts in view for four seconds or longer are left out and other seen posts go after the unseen ones. The device ranking sinks its whole batch; for a `connected` reader `SeenSinkingLoader` holds the seen posts of the server's pages back until after the last one.

Moving the reader's place from outside (the server's home reading place having moved on another device) asks first when they are in the middle of something, and otherwise just jumps (decision 19). `NavigationSnapshot.isInTheMiddle()` (`app/navigation/`) is the one definition. The reader is **not** in the middle exactly when all of these hold: the Home tab is selected and its back stack holds only `Home`; no dialog, bottom sheet or menu is open; no composer in any tab's back stack holds unsent text, content warning, media or poll (the "worth keeping" test of kept drafts, so a composer with only what it wrote itself does not count); and no post is being sent or file uploaded by the composer or the scrobble form. How far Home is scrolled does not count. `NavigationTracker` publishes the snapshot as a `StateFlow`: the shell tells it the back stacks, the composer and the scrobble form tell it their work, and an overlay that can open over Home's first screen calls `OverlayPresence` (`core/designsystem`); every new one must. A composer in a hidden tab that was not shown again since the process was restored reports nothing. DataStore holds settings and tokens. The streaming API feeds live updates through one hub per process (`StreamHub` in `core/data`), which shares one connection per account among everything that listens and closes it five seconds after the last listener leaves.

## 12. Dependency injection

Hilt, with KSP (never kapt). Pure modules stay free of Hilt: they expose plain constructors, and `:app` (or a feature module) provides them.

## 13. Direct messages

Two capabilities, shown side by side where a server has both: Mastodon-style conversations (direct-visibility posts, everywhere) and Pleroma Chats (one-to-one messages, `ChatMessages`, on Wired, Pleroma and Akkoma). Both live in `feature/dms`: one messages screen switches between the two lists (`MessagesSection`), starting on chats where the server has them, and an open chat is its own screen (`ChatViewModel`). A conversation opens as the thread of its post. Live updates reload the lists and the open chat.

## 14. Push

Push arrives through UnifiedPush: Wired's (and Mastodon's) Web Push subscription delivers straight to the UnifiedPush endpoint, with no relay server. While push is switched on in Settings, `PushRegistrar` (`core/push`, which reaches the distributor through `UnifiedPushGateway`) registers every account with a distributor app, and each new endpoint is subscribed with that account's server (`ActivityPubPush` in `protocol/activitypub`). A push message only says there is news: its content is not read; the app fetches the account's newest notifications and shows the new ones as system notifications (`SystemPushNotifier`). Turning push off or signing out ends the subscription. The app contains no Firebase and never will (decision 18). **(planned)** OEM battery savers (MIUI especially) must be documented in the app's help.

## 15. Diagnostics

No crash reporter or analytics. The app keeps a bounded in-memory log buffer (`LogBuffer` in `core/logging`) that redacts tokens and secrets as entries are written; release builds drop its debug entries. Auto-scrobble logs its listener state, each player's metadata key names and the reason for every play it does not post at Info, so release logs keep them; titles and IDs are never logged. A reader may opt in to a keep-listening foreground service (special use) with a lasting notification, so auto-scrobble is less likely to be killed; it is started only while the app is in front. Settings → Diagnostics saves it as a `.txt` file in a folder the person picks, or shares that file through the Android share sheet, headed by the app version, device, Android version and each account's handle and server capabilities. **(planned)** The header also names each account's server software and version.

## 16. Settings sync

Like WiredFE (its decision 17), settings sync through the Pleroma settings store (`/api/v1/pleroma/settings/wired-droid`, capability `SettingsStore`), using the active account when its server has one. `SettingsSync` (`core/data`) keeps the theme and whether avatars and media previews are shown in that document: it reads it when the app starts and when the active account changes, writes it three seconds after the last local change, and lets the newer change win. Failures are ignored; the next change tries again. **(planned)** Shared preferences such as the theme are also read from WiredFE's own key, so a theme chosen on the web follows to the phone.

## 17. Testing without devices

The gate never needs a phone or an emulator: Android code is tested on the JVM with Robolectric, screens are rendered with Roborazzi into reference images, and HTTP is answered by `mockHttpClient` with fixtures recorded from real servers (`src/test/resources`). Time and dispatchers are injected so tests never wait. Checking the app on a device is a human step.

## 18. Identity, distribution and signing

Application id `zone.thewired.droid` (debug builds add `.debug`, so both install side by side); app name "Wired Droid"; MIT licence.

- **Versions.** Semantic Versioning from 1.0.0. `versionName` is `X.Y.Z` and `versionCode` is `X * 1_000_000 + Y * 1_000 + Z` (1.2.3 is 1002003), so no part goes past 999. Both stay plain literals in `app/build.gradle.kts`, because F-Droid's update checker reads them there, and change only in release commits.
- **Releases** are cut from outside the repository by the release tools on the maintainer's workstation. A release is a commit on `master` that sets the version and adds the notes, an SSH-signed `vX.Y.Z` tag on it (verified against `releases/allowed_signers`), and a GitHub release with the APK, `SHA256SUMS` and its signature.
- **Notes** live in `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`, plain text of at most 500 characters; the GitHub release shows the same text. The rest of `fastlane/metadata/` is the store listing F-Droid, IzzyOnDroid and Obtainium read.
- **Signing.** The repository builds the release APK unsigned; the release tools sign it with a key that never enters the repository. Its certificate's SHA-256 is in the README, so installers can pin it. AGP's dependency-info block is turned off (`build-logic`), because F-Droid refuses APKs that carry it.
- **Distribution.** GitHub Releases (installable with Obtainium), then IzzyOnDroid and F-Droid, the latter shipping our own signed APK through a reproducible build. The Play Store is not a target: nothing may add Google Play services, Firebase or another proprietary library.
- **Updates.** The app checks GitHub's `releases/latest` for this repository at most once a day, when it comes to the front, and only while the update switch in Settings is on, which it is by default. It never checks in debug builds (a different application id) or when an F-Droid client or Obtainium installed it (`UpdateEnvironment.blocker()`). A newer release is offered with its notes, and the reader can update, wait, or skip that version. The APK is downloaded into the cache, refused unless its SHA-256 matches the release's `SHA256SUMS`, and handed to Android's `PackageInstaller`, which asks the reader to confirm and refuses a different signing key. The request carries no identifiers. The code is `core/update`.

## 19. The reading place in home

Wired Droid and WiredFE share the reader's place in the home timeline through the Mastodon markers API (`GET` and `POST /api/v1/markers`, timeline `home`). In both clients the place is the **newest entry the reader has seen**: Droid lists newest at the top, so it saves the top visible post; WiredFE lists newest at the bottom and saves the bottom visible one. The id is the timeline entry id, so for a boost it is the boost's own (`Post.timelineKey`). Ids are ordered by one helper, `TimelineKeyOrder` in `core/model`: the longer id is newer, then the characters decide, which covers numeric ids and fixed-width time-ordered ones.

- **Capability.** Only accounts with `HomeMarker` use the server: Wired and Mastodon. Pleroma and Akkoma keep only a notifications marker, so their home place stays on the device (`TimelineAnchors`, decision 11). A markers endpoint that answers 404 or 501 counts as unsupported for as long as the session lives.
- **Forward-only.** The marker is never moved back. `HomeMarkerSync` (`core/data`) remembers the newest id read from or written to the server, reads the marker again before each write, and writes only an id newer than it. The server does not enforce this. A write that answers 409 is sent once more.
- **The top.** Scrolled to the very top, the device saves no post; nothing is written to the server, which cannot say "newest" without an id.
- **Writing.** Each account writes at most once every 30 seconds, with the newest id seen by then. When the app goes to the background what waits is written at once (`ResumeObserver`), in the app's scope, not a screen's. Failures are silent and tried again with the next save.
- **Restoring.** When home opens, the newer of the device's place and the marker wins; a device with no saved post takes the marker. The server gets five seconds to answer. The list brings a saved copy up to date if the place is newer than all of it, and pages up to five pages older to find it; when it is still not there, a snackbar says the place is further back. The version of a marker that was used is kept in `TimelineUiState.markerVersion`.

A place read on another device is also looked for while the app already runs (`ReadingPlaceSync`, `app/place/`):

- **Trigger.** Every time the app comes to the front, the cold start included (`ResumeObserver.onStart`), at most once in 30 seconds. There is no minimum time away. Only the active account is checked, and only with `HomeMarker`; without it nothing is requested. There are no other triggers: two clients that are both open and in use may be in different places.
- **Deciding.** Nothing happens when the marker is absent, when it is not newer (`TimelineKeyOrder`) than the device's saved place, or when its version is the one this device last wrote, restored from or dismissed (`HandledMarkers`, one DataStore number per account, beside the anchors).
- **Jump or ask.** A reader who is not in the middle of something (`isInTheMiddle`, decision 11) is moved at once: the Home screen shows the home timeline and restores to the marker's id as when it opens, paging up to five pages or saying the place is further back, and the version is recorded. A reader in the middle is asked, and the version is recorded only when they answer.
- **The question.** A dialog titled "You read further on another device", asking "Go to @alice@example.social’s post from 14:02?" (the date too when it is not today's), or "Go to a newer post in Home?" when the post cannot be fetched. **Go there** selects Home, closes what was open above its timeline (a kept draft stays kept), restores, and then, when the post could be fetched, opens that post's thread on top of Home (the boosted post's thread for a boost); back returns to Home at the place. The other tabs' back stacks are left as they are. The jump without a question only moves Home and never opens a thread. **Stay here**, the system back and a tap outside record the version as dismissed; a newer marker asks again.
- **Notifications never ask.** The same check refreshes the unread badge, which follows the notifications marker.
