# AGENTS.md

Rules for anyone (human or AI) changing this codebase. Read `docs/ARCHITECTURE.md` too: it holds the numbered decisions these rules and the code refer to.

## What this is

Wired Droid is an Android client for the fediverse. Its first-class server is Wired ([wired-be](https://github.com/TheStranjer/wired-be)); Mastodon (4.2+), Pleroma (2.6+) and Akkoma (3.10+) are supported too, and Wired has features they lack. The app talks to servers through the Mastodon client API (plus the Pleroma extensions where a server has them), never raw server-to-server ActivityPub: the server federates (decision 3). More protocols (Matrix next) will plug in later, one at a time, as separate modules behind one interface.

It should feel like WiredFE, the web client: a dark, terminal-flavoured, 1990s-hacker look, but a phone app first and readable always (decision 9). Concretely:

- **The chrome is the hacker part.** Titles, labels, handles, timestamps, counts and buttons use the monospace face and the accent colour; small ASCII touches are welcome in empty states and headers (`> timeline`).
- **What people read stays readable.** Post text, bios and long text use the proportional body face. No l33tspeak in labels, no CRT effects by default, nothing that flashes.
- **Android stays Android.** System back, edge-to-edge, pull to refresh, 48dp touch targets, system font scaling and TalkBack all work.
- **Capabilities, not brands.** Screens check what a server can do (`capabilities.has(Capability.Polls)`), never which software it runs (decision 5).
- **Multi-account from day one.** Several accounts on several servers; the active account is always visible.

When a design choice is unclear, pick what a power user of IRC and a tiling window manager would like, then make sure someone who has never used either can still sign in and post without help.

## The gate, and what you do before it

`scripts/ci.sh` runs every check: Gradle wrapper validation, file-length limits, ktlint, detekt with every rule on (plus the Compose rules), the unit, screenshot and architecture tests with coverage, the coverage thresholds, diff coverage, Android Lint with every check on and warnings as errors, the dependency analysis and the minified release build. It keeps going after a failure, so one run reports everything that is broken, and exits 0 only when all checks pass. `.github/workflows/ci.yml` runs this same script. A change is done only when that run is green. In CI the script ends with a table of how long each check took.

**The gate runs after you finish, and not by you.** The harness runs it and hands you its output if it fails. **You never run the gate or Gradle yourself**: no `scripts/ci.sh`, no `./gradlew` or `gradle` in any form, filtered or not. Gradle runs are slow, share one build cache and daemon across every worktree on the machine, and the gate does all of it anyway. The one exception is `scripts/check-modules.sh`, step 4 below.

Your job is to make that run pass the first time:

1. **Write the tests your change needs** (see "Testing") and reason through the code you changed and its callers. If a change is wide (a shared model, the protocol interface, a convention plugin), read the code that depends on it before you finish.
2. **Satisfy the linters by construction.** Read "Linting and limits" and check your diff against it.
3. **Format with ktlint once**: `ktlint --format --relative '**/*.kt' '**/*.kts' '!**/build/**'`.
4. **Check the modules you changed**, as the last step before you finish: `scripts/check-modules.sh` followed by every module you changed a file in, e.g. `scripts/check-modules.sh :feature:timeline :app`. It compiles those modules and their tests (Kotlin warnings and Hilt graphs included) and runs their detekt, unit and screenshot tests, Android Lint and dependency analysis; it prints nothing when they pass. It takes several minutes, so run it in the foreground with your tool's longest timeout (10 minutes). If it reports a failure, fix it and run it once more; whatever still fails after that second run, leave to the gate and say so in your report. Run it at most twice per request from the harness, and only on modules you changed.

If the harness hands you a failing gate output, fix what it reports and finish; it runs the gate again.

## Commands you may run

You may run only the commands below, from the repository root. Anything not listed is forbidden; if you think you need one, stop and say so instead of improvising. Where a dedicated file-read or search tool exists, use it instead of the shell equivalents.

| Purpose | Allowed |
|---|---|
| Format | `ktlint --format --relative '**/*.kt' '**/*.kts' '!**/build/**'` |
| Check the modules you changed (step 4 above, at most twice) | `scripts/check-modules.sh :module [:module ...]` |
| Move and delete files | `mv`, `rm`, `git mv`, `git rm`, inside the repository |
| Read files (if no tool exists) | `ls`, `cat`, `head`, `tail` (never `-f`), `wc`, `diff`, `find` (read-only), `grep`/`rg` |
| Git, read-only | `git status`, `git diff`, `git log`, `git show`, `git branch` |
| Git, write | `git switch -c <branch>`, `git add <paths>`, `git commit -m` |

Everything else is forbidden. In particular, never run:

- **Builds, tests and linters (the harness runs them)**: `scripts/ci.sh`, `./gradlew`, `gradle`, `detekt`, `lint`, `adb`, the emulator, `android`. `scripts/check-modules.sh` is the only way you run Gradle.
- **Long-lived processes**: `&`, `nohup`, `disown`, `setsid`, `screen`, `tmux`, daemons of any kind. Every command runs in the foreground, once, and finishes by itself.
- **Process hunting or control**: `pgrep`, `pkill`, `kill`, `killall`, `ps`, `top`, `lsof`, `fuser`, `jobs`, `wait`.
- **Sleeping and polling**: `sleep`, `timeout`, `watch`, retry loops, `while`/`until`/`for` loops that re-check a condition.
- **Network and system changes**: `curl`, `wget`, `ssh`, `sudo`, `pacman`, `apt`, `pip`, `npm`, `mise install`/`mise use`, `sdkmanager`, editing anything outside the repository.
- **Destructive or history-rewriting commands**: `git push`, `git reset --hard`, `git checkout -- <path>`, `git clean`, `git stash`, `git rebase`, `git commit --amend`, `--force`, `--no-verify`.
- **Escape hatches**: `eval`, `bash -c`, `sh -c`, `xargs` into other commands, `python`/`perl`/`node` one-liners, and `sed -i`/`awk` to edit files. Edit files with the editing tool.

### How to run what you may run

- **Run each command once and read its whole output.** Don't re-run it hoping for a different result.
- **Two strikes.** If the same fix fails twice, stop and report what you tried and what the output said. Never try a third variation of the same idea, and never work around a block with a forbidden command.
- **Don't weaken the gate.** Never edit, to make a failure go away: `scripts/ci.sh`, `scripts/diff-coverage.py`, `.github/workflows/`, `build-logic/`, `config/detekt/detekt.yml`, `config/lint/lint.xml`, `.editorconfig`, the `kover` and `dependencyAnalysis` blocks of `build.gradle.kts`, or `architecture/`. Never delete, skip (`@Ignore`) or loosen a failing test. Fix the code. Making checks stricter is welcome. The only exception is a ticket that explicitly asks for one of these to change.
- **Stay in the repo**, leave no scratch files in it, and commit only when asked. Non-interactive commands only.

## Linting and limits

- **No suppressions, anywhere.** No `@Suppress`/`@file:Suppress`, no `@SuppressLint`, no `tools:ignore`, no `ktlint-disable` comments, no detekt or lint baseline files, no `@Ignore`d tests, no Kover exclusions for hand-written code. If a rule fires, change the code.
- **Kotlin compiler**: every warning is an error (`allWarningsAsErrors`), and library modules use explicit API mode, so every public declaration states `public` and its type.
- **detekt** runs every rule (`allRules`), with type resolution, plus the Compose rules. These are the ones that bite; check your diff against each:
  - Every declaration, public or private, gets a KDoc comment; the first sentence says what it is for.
  - Composables are PascalCase nouns and take `modifier: Modifier = Modifier` as their first optional parameter; other functions are camelCase verbs, at least 3 characters.
  - Boolean properties and locals start with `is`, `has` or `are`.
  - Named arguments in production code whenever a call passes more than one argument of the same type, or passes a literal (`ServerSoftware(name = ..., version = ...)`). Tests may pass arguments positionally.
  - One public top-level class per file, named like the file. Extension functions on it may share the file.
  - Data classes hold data only: behaviour goes in extension functions next to them.
  - No `!!`, no `lateinit` outside tests, no `GlobalScope`, no `runBlocking` outside tests, no `println`, no `Thread.sleep`.
  - String literals with escapes become raw strings (`"""{"ok":true}"""`).
  - Interpolating a nullable value needs an explicit fallback (`${message.orEmpty()}`).
  - `?: return` / `if (...) return` guards are fine; otherwise at most 2 `return`s per function.
  - Prefer `asSequence()` for chains of 3 or more collection operations.
- **Size limits are hard**: 400 lines per production Kotlin file, 600 per test file, 1000 for any other text file; 60 lines per function; cyclomatic complexity 10; nesting depth 3; 5 function parameters (7 for constructors; data classes and composables' defaulted parameters exempt). When you hit one, split along a real seam. Don't compress code to fit.
- **Android Lint** runs on the app and on every Android library module, every check with warnings as errors, test sources included, so a module is linted (with its dependencies) before the app uses it. Don't add `tools:ignore` or a baseline; fix the cause.
- **Architecture tests** (`architecture/`) enforce the layering, isolation and naming rules of "Layout" below. A failure names the file and the decision it breaks.
- **Dependency analysis** fails on unused dependencies and wrong configurations (`implementation` vs `api` vs `runtimeOnly`). Declare exactly what a module's code uses.

## Layout

```text
app/                    the application: MainActivity, Hilt wiring, navigation, screens until they move to feature/
core/model/             pure Kotlin: protocol-neutral types (Handle, ServerAddress, ProtocolId, ...)
core/protocol/          pure Kotlin: ProtocolAdapter, ProtocolRegistry, Capabilities, Detection
core/richtext/          pure Kotlin: parses post HTML into a safe RichNode tree (the one sanitizer)
core/datastore/         Android: DataStore-backed storage; the encrypted token store
core/designsystem/      Android: the Wired themes, fonts and shared Compose components
core/ui/                Android: Compose components that know about content (rich text, posts)
core/testing/           pure Kotlin: test helpers (fixtures, mock HTTP, FailureDiagnostics); used only by tests
core/composetesting/    Android: WiredComposeRule, the Compose test rule every UI test uses; used only by tests
protocol/activitypub/   pure Kotlin: the fediverse through the Mastodon client API
feature/<name>/         Android: one vertical slice per screen or flow (added by tickets)
architecture/           Konsist tests over every module's sources
build-logic/            Gradle convention plugins; every module applies them
config/                 detekt and Android Lint configuration
scripts/                the gate, and check-modules.sh (its Gradle checks for named modules)
```

- **Every module applies exactly one base convention plugin** (`wired.android.application`, `wired.android.library` or `wired.kotlin.library`) plus the feature plugins it needs (`wired.compose`, `wired.hilt`, `wired.serialization`), all by alias from `gradle/libs.versions.toml`. Never configure Android, Kotlin, detekt, Lint or Kover in a module's own build file; that belongs in `build-logic/`.
- **Dependencies flow downward only**: `app` → `feature/*` → `core/*`; `app` → `protocol/*` → `core/protocol` → `core/model`. A feature never imports a protocol module, a protocol module never imports another, and core never imports `protocol/` (decision 3).
- **Pure modules** (`core/model`, `core/protocol`, `core/testing`, `protocol/*`) never import `android.*` or `androidx.*` (decision 2).
- **Core never names a protocol or a server brand**, not even in comments (decision 3). Brand names live only in the protocol module that handles them.
- **Packages** are `zone.thewired.droid.<module path with dots>`, e.g. `zone.thewired.droid.core.designsystem.theme`; every file's package matches its directory.
- **Sources** live in `src/main/kotlin` and `src/test/kotlin`, never `java/`.
- A new module is one line in `settings.gradle.kts`, a build file that applies the convention plugins, and a `namespace` for Android modules. Coverage picks it up automatically.

## Conventions

### Naming

| Thing | Style | Example |
|---|---|---|
| Kotlin files | `PascalCase`, named after their one top-level class | `ProtocolRegistry.kt` |
| Composable functions | `PascalCase` noun | `PromptHeader` |
| Other functions, properties | `camelCase` | `detect`, `isPleromaDialect` |
| Constants (`const val`, object vals) | `SCREAMING_SNAKE_CASE` | `DISCOVERY_PATH` |
| Classes, objects, enum entries | `PascalCase` | `Capability.ChatMessages` |
| Test classes | the class under test + `Test` | `HandleTest` |
| Test functions | a backticked sentence | `` `rejects malformed handles` `` |
| Resources | `lower_snake_case` | `home_title`, `ic_launcher_background` |
| Modules | `lowercase`, dash-separated | `protocol/activitypub`, `feature/timeline` |

Acronyms are words: `HttpClient`, `NodeInfoClient`, not `HTTPClient`.

### Kotlin and Android, as of 2026

Much Android training data predates these; follow the right-hand column.

| Never | Always |
|---|---|
| XML layouts, Views, Fragments | Jetpack Compose, one Activity |
| Material 2 (`androidx.compose.material`) | Material 3 (`androidx.compose.material3`) |
| Navigation 2 (`NavHost`, string routes) | Navigation 3 (`NavDisplay`, `@Serializable` `NavKey` back stack) |
| LiveData, RxJava | `StateFlow`/`Flow`, collected with `collectAsStateWithLifecycle` |
| kapt | KSP |
| Gson, Moshi | kotlinx.serialization |
| Retrofit, Volley | Ktor client with the OkHttp engine |
| `AsyncTask`, `Handler` threads | coroutines with injected dispatchers |
| Accompanist | the AndroidX/Compose replacement |
| `EncryptedSharedPreferences` | DataStore, secrets encrypted with an Android Keystore key (Tink) |
| `SharedPreferences` | DataStore |
| `kotlin-android` plugin, `kotlinOptions {}` | AGP's built-in Kotlin; compiler options live in `build-logic/` |
| `compileSdk = 34`-style values in modules | the catalog's SDK levels, applied by `build-logic/` |
| `createComposeRule()`, `createAndroidComposeRule()` | `WiredComposeRule()`, `WiredComposeRule.forActivity(...)` from `core/composetesting` (the v2 rule, plus failure diagnostics) |

- Edge-to-edge is mandatory: every screen handles insets (`safeDrawingPadding()` or `Scaffold` insets).
- ViewModels expose one immutable `UiState` as `StateFlow` and take events as functions; composables never call repositories.
- Inject a `CoroutineDispatcher` and a `kotlin.time.Clock` wherever code waits or reads the time, so tests control both.
- Return results, not exceptions, across module boundaries (`Detection`, sealed result types). Catch the specific exceptions you expect, never `Exception` or `Throwable`.

### Compose and the design system

- Colours come only from `WiredTheme.colors` (or `MaterialTheme.colorScheme`); a `Color(0x...)` literal outside `core/designsystem` fails the architecture tests (decision 9).
- Text styles come from `MaterialTheme.typography`: titles and labels are monospace, body styles proportional. Don't set a `fontFamily` by hand.
- Every interactive element has an accessible name, every image a `contentDescription` (or `null` if decorative), every touch target at least 48dp.
- Shared components go in `core/designsystem/component`, each with a screenshot test.

### User-facing text

- Every user-facing string is a resource in `app/src/main/res/values/strings.xml` (or the owning module's `values/strings.xml`), read with `stringResource()`. A literal in `Text(...)`, `contentDescription = ...` and the like fails the architecture tests (decision 10).
- Edit only the English `values/strings.xml`. Prism translates it into the other locales after it lands on `master`; **never hand-edit a `values-xx/strings.xml`**. A hand translation goes in `.prism/exceptions.json`.
- Placeholders are positional (`%1$s`, `%2$d`); plurals use `<plurals>` with `pluralStringResource()`. Whole sentences per string; never concatenate translated fragments.
- No markup inside strings (`<b>`, `<xliff:g>`): Prism skips them.

### Security

- Post, bio and display-name HTML comes from arbitrary servers and is hostile. It is rendered only through the one sanitizing renderer (when it exists); never feed it to a WebView or `Html.fromHtml` directly.
- Tokens and other secrets are never logged, never put in a URL, and never written outside the encrypted token store.
- No plain HTTP. Debug-only network config may trust a local CA for FedLab; release builds never.
- No third-party SDKs that phone home: no analytics, no crash reporters, no ads, no Firebase.
- Never commit secrets, keystores or `.env` files.

### Dependencies

- Every dependency and plugin is declared in `gradle/libs.versions.toml` with an exact version and used by alias. Never write a version in a module build file; dynamic (`1.+`) and SNAPSHOT versions fail the build.
- Use only releases at least 7 days old. Say in the commit why you added a dependency.
- Prefer a small function in the module that needs it over a new library.

## Testing

- Unit tests sit in the module's `src/test/kotlin`, next to the code's package. Android code is tested on the JVM with Robolectric; the gate never needs a device or an emulator.
- **Every code path you add or change is tested**: success, error and edge cases. The gate enforces it: every line you change in production code must run in a test (diff coverage against `master`, 100%), and the whole project stays at 95% line coverage. There is no way to exclude code from coverage, and none may be added.
- Test behaviour through the public API or the rendered UI (`onNodeWithText`, semantics); never test private functions through reflection.
- **Never wait on real time.** Use `runTest` and virtual time, an injected `Clock` and dispatcher. No `Thread.sleep`, no real `delay`.
- **No real network.** HTTP tests use `mockHttpClient` from `core/testing` with fixtures recorded from real servers under `src/test/resources`; a protocol test covers each supported server family and asserts they map to the same internal shape.
- **Screenshot tests** (Roborazzi) cover every screen and shared component, in every theme where colour matters. The gate re-records the images into `src/test/screenshots/`, so a screen that fails to render fails the gate and every changed image shows up in the diff for a person to review. Never edit, add or delete those images by hand, and say in your report which screens you changed on purpose.

### Breadcrumbs and failure diagnostics

You see test failures only as output, the gate's or `scripts/check-modules.sh`'s, so a failing test has to explain itself there. Two things make it do so.

- **Code leaves breadcrumbs.** Code that works asynchronously or across a boundary (view models, repositories, paging sources, session and account lookups, anything that waits) takes a `LogSink` (`core/logging`) and writes one `LogLevel.Debug` line per step: when the work starts, what came back, and when it fails. For example `load requested (home, refresh)`, `page arrived: 20 posts, next cursor present`, `load failed: NotFound`. Say what happened, with the values that decide what happens next; never secrets (`Redaction` runs on every entry, and the security rules above stand). The app's buffer drops `Debug` entries in release builds, so breadcrumbs cost nothing there.
- **Tests print what was going on, only when they fail.** Every Compose test makes its rule with `WiredComposeRule()` (or `WiredComposeRule.forActivity(...)`) from `core/composetesting`; the architecture tests enforce it. Pass its `log` wherever the code under test takes a `LogSink`. A test without Compose that waits on coroutines uses `@get:Rule val diagnostics = FailureDiagnostics()` from `core/testing` and passes `diagnostics.log`. A passing test prints nothing. A failing one prints a report, which the gate shows under that test: the breadcrumbs with their times since the test started, what was on the screen, every live coroutine and the line it is suspended at, and the threads' stacks.
- **Read the report before you change anything.** When a test timed out waiting for something, the last breadcrumb says how far the work got, and the coroutine dump says where it is stuck. If the report doesn't show enough to tell, add breadcrumbs at the steps in between; that is part of the fix.

## Releases and versioning

- `versionCode` and `versionName` in `app/build.gradle.kts` change only in release commits, never in a ticket.
- Release APKs are signed with a key that never enters this repository.
- Commit messages: a subject line of at most 50 characters, a blank line, and a body wrapped at 72 characters saying what the change does for the project. No Markdown.
