# AGENTS.md

Guidance for AI agents working in this repository.

## What this is

**Ocho** is a native Android interval timer (Kotlin, Compose, Hilt) with four modes:
EMOM, Tabata, AMRAP and Custom Timer. Read `README.md` for the feature list and usage, and
`docs/ARCHITECTURE.md` for the package layout, session ownership, the unified
workout stack, and the drift-free timing explanation; none of it is repeated here.

Package root is `dev.danielkindl.ocho`. The app was previously EMOM Timer, then DK
Timer. If you find those names anywhere, they are stale.

## Verification

- Run: `./gradlew assembleGithubDebug`, then install `app/build/outputs/apk/github/debug/app-github-debug.apk` with `adb install -r`. It is `dev.danielkindl.ocho.debug`, beside the stable app.
- Exercise: `tools/device-test.sh WorkoutJourneyTest`. It opens the real app on the connected phone, sets a workout, runs it to the end on the real clock, and pauses, resumes and stops another one (about 30 s after the build).
- Fast check: `./gradlew testGithubDebugUnitTest` (about 15 s after a change).
- Focused check: `./gradlew testGithubDebugUnitTest --tests '*TabataEngineTest'`, or `tools/device-test.sh SessionLayoutTest` for a screen.
- Full check: `./gradlew check` (about 3 min): tests, detekt and lint. Run it before each handoff. For a change to a screen or to a session, also run `tools/device-test.sh` (all device tests, about 70 s after the build).
- Website: in `website/`, `npm ci`, then `npm run build && npm run verify` (about 5 s). For a change to the home page, also run `CHROME=<chrome binary> npm run check:page` (about 20 s): it scrolls through the page in a real browser.
- Reproduce: `tools/device-test.sh <Class>#<method>`. With `SKIP_BUILD=1` it runs the last build again.
- Diagnose: unit tests in `app/build/reports/tests/`, lint in `app/build/reports/lint-results-*.html`, detekt in `app/build/reports/detekt/`, device tests in `app/build/device-test.log` and `app/build/device-test.logcat`.
- Oracle: `app/src/test`, `app/src/testGithub`, `app/src/androidTest`, `detekt.yml`, the `lint` block in `app/build.gradle.kts`, `website/scripts/verify.mjs`, `website/scripts/check-page.mjs`. Add new checks freely. Do not change or remove an existing expectation, skip or runner setting without the owner's decision.

CI on a pull request runs the unit tests and detekt, and compiles the device tests. Lint runs
only in the release workflow. A website change also runs the three website checks. No workflow
runs the device tests: hosted emulators were not reliable (`docs/TESTING.md`).

## Other commands

```bash
./gradlew koverLogGithubDebug                # line coverage per package
./gradlew assembleGithubDev -PdevBuildNumber=1 # GitHub dev-channel APK
./gradlew bundlePlayRelease                  # signed Play AAB
./gradlew assembleGithubRelease              # signed GitHub APK
```

If Gradle reports an invalid `JAVA_HOME`, do not repoint it. The machine-scope
variable is maintained by the JDK installer and is correct; a stale *user*-scope
copy shadowing it is what breaks, and repointing that only defers the next break to
the following patch release. Delete the user-scope `JAVA_HOME`, and any user-scope
`PATH` entry naming a specific JDK version, so the machine values apply again.

## Rules

**Warnings are errors.** Kotlin, detekt, and Android Lint all fail on warnings.
Four lint checks are disabled in `app/build.gradle.kts` because they report on the
environment, not the code; don't add to that list to make a build pass.

**Everything public in the app source sets needs KDoc**, enforced by detekt. Write *why*,
not *what*: the code already says what. `TimerEngineImpl`'s header is the standard.
Tests are exempt; their names already state intent.

**`domain/` must not import `android.*`.** `Clock` in `core/` exists so engine logic
is testable without Android. `BuildConfig` is read only by the DI modules: shared
build-type behavior lives in `di/AppModule.kt`, while GitHub updater configuration
lives in `github/.../di/GithubDistributionModule.kt`.

**No business logic in composables.** It belongs in the ViewModel or domain layer.

**The engines are drift-free.** They compute elapsed time as
`startTime + N × interval` and track `totalPausedMs` separately, never accumulating
per-tick deltas. Preserve this in `domain/engine/`.

**One stack serves every mode.** One setup screen, one session screen, one preset
type, two routes. A new mode is a `SessionRequest` variant, a `WorkoutEngine` adapter,
a home card and the compiler-directed branches that connect planning, engines,
navigation, and setup. Do not
add a screen or a preset type per mode; that is what this release removed.

**Never read, print, or commit** `keystore.properties`, `release.keystore`, or
`local.properties`. They hold real signing secrets and are gitignored.

## Layout

`core/` clock and formatting · `domain/` model, engines, repository interfaces ·
`data/` DataStore repos, audio, vibration, `session/` (foreground service) ·
`github/` GitHub APK updater and `play/` Play distribution hooks without an updater · `ui/`
screens and ViewModels · `di/` shared Hilt bindings.

## Parallelising with subagents

You may dispatch subagents freely, and they may dispatch their own. Independent work
should run in parallel rather than in sequence.

**One hard constraint: only one agent runs Gradle.** The daemon takes an exclusive
lock, so concurrent builds either block or fail confusingly. Tell every subagent not
to run Gradle, keep verification on your own thread, and run `./gradlew check` once
after their edits land.

Good candidates, because they touch disjoint files and need no build:

- Documentation (`README.md`, `docs/`, `CONTRIBUTING.md`, `SECURITY.md`)
- CI workflow YAML, which validates with `py -c "import yaml; ..."`
- Codebase exploration, where you want a conclusion rather than the file contents

Poor candidates: anything editing the same file as another agent, and anything whose
correctness only shows up in a build.

Subagents start cold, so give each one the file paths, the constraints it must not
break, and the repo's writing rules. Assume it knows nothing about this conversation.
A subagent that has to rediscover context costs more than doing the work yourself.

## Update channels

Two, mutually invisible. **Stable** reads `releases/latest`, which GitHub defines as
excluding prereleases. **Dev** installs as `dev.danielkindl.ocho.dev` alongside the
stable app and reads prereleases only. Every push to `dev` publishes one
automatically.

Dev tags contain a hyphen (`v3.1.0-dev.12`); `release.yml` skips those refs and
excludes them from its `git describe` calls. Don't remove either guard.

## Commits and releases

[Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/), enforced by
`.githooks/commit-msg` (enable with `git config core.hooksPath .githooks`) and by
`commit-lint.yml`. Types: `feat fix build chore ci docs style refactor perf test
revert`.

[SemVer](https://semver.org/). `release.yml` fails the build if the tag's bump level
is smaller than the commits since the last tag require. A `feat:` needs at least a
minor. Use `!` only when a release costs something on the device: a reinstall, or
wiped presets.

All work branches off `dev`. `main` advances only via release PR. See
`CONTRIBUTING.md` for the release checklist.

## Testing

`domain/`, `data/repository`, the GitHub `data/update`, and the non-Compose parts of `ui/`
(setup state, timeline segments) have unit tests. Composables are thin by design: the
device tests cover their layout and accessibility, and one complete workout.

**Coverage is reported, never gated.** `./gradlew koverLogGithubDebug` prints it per
package; CI copies that into the job summary. Do not add a threshold, and do not
write tests to move the number. If a figure looks wrong, check the exclusions in the
`kover` block before writing anything.

Hosted emulator attempts had repeated startup failures and an instrumentation failure; do
not restore that job without a separate reliability and cost investigation.
