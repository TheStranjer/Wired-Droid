# Wired Droid

An Android client for the fediverse, built first for Wired ([wired-be](https://github.com/TheStranjer/wired-be)) and also working with Mastodon (4.2+), Pleroma (2.6+) and Akkoma (3.10+). It has the dark, terminal-flavoured look of [WiredFE](https://github.com/TheStranjer/wired-fe), Wired's web client, and is built so that other protocols (Matrix next) can be added one at a time.

**Status:** foundations. The app builds, installs and opens on a placeholder screen; it can already tell which servers it supports and what they can do. Signing in, timelines and posting come next.

## Building

Requirements: JDK 21 and ktlint (both pinned in `mise.toml`: `mise install`), and the Android SDK with `ANDROID_HOME` set (or at `~/Android/Sdk`). Gradle downloads every other SDK package it needs.

```sh
./gradlew :app:assembleDebug    # build the debug APK
./gradlew :app:installDebug     # install it on a connected phone or a running emulator
scripts/ci.sh                   # the whole gate: every linter and test; exit 0 means green
```

Debug builds install as `zone.thewired.droid.debug`, next to a release install.

## Developing against FedLab

FedLab runs real Wired, Mastodon and Pleroma servers on `*.test` host names behind a local HTTPS proxy on port 9443. Debug builds resolve every `*.test` host to the development machine and trust user-installed certificates; release builds do neither.

Sign in to a FedLab server as `wired1.test:9443` (or another `*.test` host with port 9443).

- **Emulator:** nothing else is needed besides installing FedLab's CA certificate on the emulator as a user certificate. The emulator reaches the development machine at `10.0.2.2`, the default `DEV_SERVER_ADDRESS` of debug builds.
- **USB phone:** install the same CA certificate as a user certificate, run `adb reverse tcp:9443 tcp:9443`, and build with `DEV_SERVER_ADDRESS` set to `127.0.0.1` in the debug build type of `app/build.gradle.kts`. Don't commit that change.

## Layout

| Module | What it holds |
|---|---|
| `app/` | the application: Activity, navigation, dependency injection, screens |
| `core/model/` | protocol-neutral types |
| `core/protocol/` | the protocol interface, the registry and capabilities |
| `core/designsystem/` | the Wired themes, fonts and shared components |
| `core/testing/` | test helpers |
| `protocol/activitypub/` | the fediverse, through the Mastodon client API |
| `architecture/` | tests that enforce the module rules |
| `build-logic/` | Gradle convention plugins |

`docs/ARCHITECTURE.md` explains the design decisions; `AGENTS.md` is the rule book for changing the code; `docs/ADDING_A_PROTOCOL.md` is the playbook for a new protocol.

## Licence

MIT (see `LICENSE`). JetBrains Mono, bundled in `core/designsystem`, is under the SIL Open Font License 1.1 (`core/designsystem/FONT-LICENSE-OFL.txt`).
