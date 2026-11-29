# Adding a protocol

Read decisions 2, 3 and 5 of `docs/ARCHITECTURE.md` first. This is the order of work; each numbered step is sized to be one ticket. `<id>` is the protocol's id (`matrix`), `<Name>` its name in code (`Matrix`). Copy from `protocol/activitypub`, the first protocol.

## 1. Create the module

- `settings.gradle.kts`: `include(":protocol:<id>")`.
- `protocol/<id>/build.gradle.kts`: apply `wired.kotlin.library` (plus `wired.serialization` if it reads JSON); `api(projects.core.protocol)`; tests use `projects.core.testing`.
- Package `zone.thewired.droid.protocol.<id>`. The module stays pure Kotlin: no `android.*` or `androidx.*`.
- Coverage, detekt, Lint and the architecture tests pick it up with no further change.

## 2. Implement the adapter

- `<Name>.kt`: `public object <Name> { public val ID: ProtocolId = ProtocolId("<id>") }`.
- `<Name>Adapter.kt`: `public class <Name>Adapter(...) : ProtocolAdapter` with `id = <Name>.ID`, a `signIn` flow (`SignInFlow`, decision 7) and `detect(server)`, which returns `Detection.Supported` with the server's `Capabilities`, or `Detection.Unsupported` with an `UnsupportedReason`. Network and parse failures become `UnsupportedReason.Unreachable`; never let an exception escape.
- Brand names, version tables and wire formats stay inside this module.

## 3. Map the protocol's features to capabilities

- Reuse existing `Capability` values where the meaning is the same (`Polls`, `Editing`, ...).
- A feature with no existing capability gets a new `Capability` entry in `core/protocol`, named for what the user can do, never after the protocol. Add it in its own ticket, before this one.

## 4. Record fixtures and test

- Record real server answers into `protocol/<id>/src/test/resources/` (with a `README.md` saying where each came from), and test `detect` against each server family the protocol supports, through `mockHttpClient`.
- Test every failure path: unreachable, unreadable, unsupported software, too old.

## 5. Register it

- `app/build.gradle.kts`: `implementation(projects.protocol.<id>)`.
- `app/src/main/kotlin/zone/thewired/droid/di/ProtocolModule.kt`: one `@Provides @IntoSet` function returning the adapter, and a line in `ProtocolModuleTest` asserting the id is registered.
- Nothing in `core/` or `feature/` changes.

## 6. Document it

- Add the protocol to decision 3 of `docs/ARCHITECTURE.md`, its supported servers to decision 6, and any new capability to decision 5.
