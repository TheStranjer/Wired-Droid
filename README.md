# Wired Droid

An Android client for the fediverse, built first for Wired ([wired-be](https://github.com/TheStranjer/wired-be)) and also working with Mastodon (4.2+), Pleroma (2.6+) and Akkoma (3.10+). It has the dark, terminal-flavoured look of [WiredFE](https://github.com/TheStranjer/wired-fe), Wired's web client, and is built so that other protocols (Matrix next) can be added one at a time.

The app talks to servers through the Mastodon client API, plus the Pleroma extensions where a server has them. Screens check what a server can do (polls, quotes, reactions, chats, editing, streaming and so on), not which software it runs, so a feature shows up wherever the server supports it.

## Features

- **Accounts:** several accounts on several servers, signed in with OAuth, with the active one always visible and an unread count for each in the switcher. Tokens are kept encrypted on the device.
- **Timelines:** home, local, federated and list timelines, cached on the device, with pull to refresh, live updates over streaming and the reading position saved.
- **Posts:** favourite, boost, bookmark, quote, emoji and custom-emoji reactions, polls, link previews, content warnings and server-side content filters. Edit, delete, pin and report from the post menu.
- **Composer:** replies, quotes, mentions and DMs, media with alt text, polls, Markdown, post language, visibility, scheduled posts, edits of your own posts and drafts kept per account.
- **Threads, profiles and search:** profiles with posts, replies, media and pinned tabs, follower and following lists, profile editing, follow requests, mute and block. Search covers posts, accounts and hashtags.
- **Notifications:** grouped and filtered by kind, marked read as you see them, with push through [UnifiedPush](https://unifiedpush.org/) (no Google services).
- **Direct messages:** conversations, plus chats on servers that have them.
- **Media viewer** for images and video.
- **Scrobbling:** post what you listen to from a link (YouTube, SoundCloud, Bandcamp, Spotify, Deezer, Apple Music or any page), or let auto-scrobble pick it up from music players. Profiles show listen history.
- **Settings:** three themes (Wired, Lain, Bnet), avatar and media toggles, posting defaults and content filters, synced across devices on servers that store app settings.
- **Languages:** English, German, Spanish, Japanese, Russian and Simplified Chinese.

No analytics, crash reporters, ads or other third-party SDKs that phone home.

## Installing

Download the APK from [Releases](https://github.com/TheStranjer/Wired-Droid/releases), or add this repository to [Obtainium](https://github.com/ImranR98/Obtainium) to get updates. Copies installed from GitHub Releases check for updates themselves once a day, which can be turned off in Settings. Releases follow [Semantic Versioning](https://semver.org/). Every APK is signed with this certificate; check it with [AppVerifier](https://github.com/soupslurpr/AppVerifier) or `apksigner verify --print-certs`:

```text
zone.thewired.droid
15:26:24:F8:3C:05:1F:34:53:27:07:91:F3:5D:5C:19:2B:BD:4C:15:65:E2:41:BB:18:92:0B:6D:3F:17:95:0D
```

Each release's `SHA256SUMS` is signed with the SSH key in [`releases/allowed_signers`](releases/allowed_signers):

```sh
ssh-keygen -Y verify -f allowed_signers -I releases@wired-droid -n wired-droid-release -s SHA256SUMS.sig < SHA256SUMS
```

## Building

Requirements: JDK 21 and ktlint (both pinned in `mise.toml`, so `mise install` sets them up), and the Android SDK with `ANDROID_HOME` set. Gradle downloads every other SDK package it needs. The app runs on Android 10 (API 29) and later.

```sh
./gradlew :app:assembleDebug    # build the debug APK
./gradlew :app:installDebug     # install it on a connected phone or a running emulator
scripts/ci.sh                   # every linter and test; exit 0 means all checks pass
```

Debug builds install as `zone.thewired.droid.debug`, next to a release install.

`scripts/ci.sh` is the same gate CI runs: ktlint, detekt with every rule on, Android Lint with warnings as errors, unit, screenshot and architecture tests, coverage thresholds (95% overall, 100% of changed lines), dependency analysis and the minified release build.

## Layout

| Module | What it holds |
|---|---|
| `app/` | the application: Activity, navigation, dependency injection |
| `feature/*` | one module per screen or flow: `signin`, `timeline`, `thread`, `profile`, `search`, `notifications`, `dms`, `compose`, `lists`, `media`, `settings`, `scrobble`, `autoscrobble`, `admin` |
| `core/model/` | protocol-neutral types |
| `core/protocol/` | the protocol interface, the registry and capabilities |
| `core/data/` | repositories, account sessions and paging |
| `core/database/` | the Room databases: the timeline cache, seen posts and on-device ranking's impressions |
| `core/datastore/` | settings and the encrypted token store |
| `core/designsystem/` | the Wired themes, fonts and shared components |
| `core/ui/` | components that know about content, such as posts and rich text |
| `core/richtext/` | the parser that turns post HTML into a safe tree |
| `core/push/` | push notifications through UnifiedPush |
| `core/logging/` | the log buffer and its redaction |
| `core/nowplaying/`, `core/trackinfo/` | what music players report, and what a link plays, for scrobbles |
| `core/testing/`, `core/composetesting/` | test helpers |
| `protocol/activitypub/` | the fediverse, through the Mastodon client API |
| `architecture/` | tests that enforce the module rules |
| `build-logic/` | Gradle convention plugins |

`docs/ARCHITECTURE.md` explains the design decisions; `docs/ADDING_A_PROTOCOL.md` is the playbook for a new protocol.

## Licence

MIT (see `LICENSE`). JetBrains Mono, bundled in `core/designsystem`, is under the SIL Open Font License 1.1 (`core/designsystem/FONT-LICENSE-OFL.txt`).
