# Architecture

Developer documentation for Ocho: how to build it, how the code is laid out, and why
the parts that look unusual are the way they are. For installing and using the app,
see the [README](../README.md).

---

## Build requirements

| Tool | Version |
|------|---------|
| Android Gradle Plugin | `agp` in `gradle/libs.versions.toml` |
| Kotlin | `kotlin` in `gradle/libs.versions.toml` |
| Gradle wrapper | `gradle/wrapper/gradle-wrapper.properties` |
| JDK | 21 |
| Compile SDK | 37.2 |
| Min Android SDK | 26 (Android 8.0) |
| Target SDK | 36 |

```bash
./gradlew check                            # tests + detekt + lint
./gradlew testGithubDebugUnitTest          # GitHub flavor JVM tests
./gradlew testPlayDebugUnitTest            # Play flavor JVM tests
./gradlew assembleGithubDebug              # GitHub debug APK
./gradlew assemblePlayDebug                # Play debug APK
./gradlew assembleGithubDev -PdevBuildNumber=1 # GitHub dev-channel APK
./gradlew bundlePlayRelease                # signed Play AAB
./gradlew assembleGithubRelease            # signed GitHub APK
```

Warnings fail the build. Kotlin, detekt, and Android Lint all run with
warnings-as-errors, and every public declaration in the app source sets must have
KDoc.

---

## Release signing

Create `keystore.properties` in the project root (gitignored):

```properties
storeFile=release.keystore
storePassword=yourStorePassword
keyAlias=yourKeyAlias
keyPassword=yourKeyPassword
```

CI uses the environment variables `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`,
`KEY_ALIAS`, and `KEY_PASSWORD` instead.

---

## Package layout

Clean Architecture with MVVM. The domain layer contains no `android.*` imports,
which is what makes the timing logic testable without an emulator.

```
app/src/main/kotlin/dev/danielkindl/ocho/       # shared source
├── DistributionStartup.kt                     # flavor-provided app startup hook
├── core/               Clock (injectable, for deterministic tests), duration formatting
├── domain/
│   ├── model/          TimerConfig, TabataConfig, AmrapConfig, CustomConfig, events, WorkoutPreset,
│   │                   SessionRequest (sealed, one variant per mode), SessionSnapshot
│   ├── engine/         AbstractPausableEngine, TimerEngine + impl, TabataEngine + impl,
│   │                   and a factory each. WorkoutEngine is the mode-agnostic strategy
│   │                   interface over them, implemented by EmomWorkoutEngine,
│   │                   TabataWorkoutEngine, AmrapWorkoutEngine and CustomWorkoutEngine, resolved by
│   │                   WorkoutEngineFactory
│   └── repository/     Repository interfaces
├── data/
│   ├── audio/          ToneAudioPlayer (ToneGenerator on STREAM_ALARM)
│   ├── vibration/      VibrationManager
│   ├── feedback/       FeedbackTrigger, settings-gated sound and vibration used by every mode
│   ├── session/        SessionController (singleton owner of the running session),
│   │                   SessionService (foreground service + partial wake lock),
│   │                   SessionNotifications (ongoing notification and its controls),
│   │                   AndroidSessionServiceLauncher (starts and stops the service)
│   └── repository/     DataStore implementations over a shared JsonListDataStore
├── di/                 Shared Hilt bindings and build-type-dependent preset setup
└── ui/
    ├── navigation/     AppNavigation, one setup and one session route for every mode
    ├── home/           Last workout, presets and mode selection
    ├── setup/          One setup screen, state and ViewModel for every mode
    ├── session/        One session screen and ViewModel for every mode
    ├── settings/       Settings + distribution-specific update hook
    ├── onboarding/     Two-step first-run setup before the normal app flow
    ├── licenses/       Third-party licence notices
    ├── components/     WheelPicker, DurationPicker, PlanStrip, session scaffolding
    └── theme/          Colour ramp, three-typeface system, Material 3 scale

app/src/github/                                     # GitHub-only source
├── data/update/        GitHub Releases API, strict asset policy, persisted downloads,
│                       DownloadManager, PackageInstaller
├── domain/model/       Update models and semantic-version comparison
├── domain/repository/  Update repository interface
├── di/                 GitHub updater bindings and startup check
└── ui/settings/        GitHub updater controls

app/src/play/                                       # Play-only source
├── di/                 No-op startup binding for the shared application hook
└── ui/settings/        No-op update-section hook; the Updates group is omitted
                        from Play Settings entirely
```

---

## Localization boundary

The app is English-only today, but user-facing Android copy is kept in
`app/src/main/res/values/strings.xml` and the generated locale configuration declares
English as the default. Compose resolves text with `stringResource()` and quantity
aware `pluralStringResource()`; services and receivers use `Context.getString()`.
Setup and preset models expose structured durations and patterns rather than English
labels, so future translations do not require changes to timing or persistence code.

The Astro website follows the same boundary in `website/src/i18n/en.ts`, with shared
access through `website/src/i18n/index.ts`. The repository's localization workflow,
including how to add a second locale, is documented in
[docs/LOCALIZATION.md](LOCALIZATION.md).

---

## Session architecture

A workout has to outlive the screen that started it. Rotation, backgrounding, and the
system reclaiming the activity all destroy the session screen, and none of them are a
reason to end someone's set. Three pieces exist for that.

**`SessionController` owns the session.** It is a `@Singleton` and it runs the workout
on its own `CoroutineScope`, not on a `viewModelScope`. A scope tied to the UI is
cancelled when the UI goes away, which would take the engine coroutine with it. Because
the controller is the owner, the session ViewModels are observers of its snapshot flow
rather than holders of a timer.

**`SessionService` keeps the process and the CPU alive.** It is a foreground service, so
Android will not freeze or kill the process, and it additionally holds a
`PARTIAL_WAKE_LOCK`. The second part is the one that is easy to miss: foreground status
does not stop the CPU sleeping, and the engines advance with `delay()`, which does not
fire while the device dozes. Without the wake lock, a locked screen means the clock
silently falls behind and interval cues go missing. The service owns neither the session
nor its timing, it observes the controller and posts the ongoing notification.

**`WorkoutEngine` keeps mode out of everything downstream.** It is a strategy interface
implemented by `EmomWorkoutEngine`, `TabataWorkoutEngine`, `AmrapWorkoutEngine` and
`CustomWorkoutEngine`, so the controller, the service, and the notification never learn
which mode is running. The single branch on mode lives in `WorkoutEngineFactory`, as a
`when` over the sealed `SessionRequest`. Sealing the request means adding a mode turns that `when` into a
compile error instead of a silent gap.

---

## One stack for every mode

Above the session layer there is one of everything: one setup screen and state, one
session screen, one preset type and one preset store. Modes differ only in which
duration fields they use, so a screen per mode meant copying validation, preset
handling and session rendering for each one. Adding AMRAP under that arrangement would
have cost roughly 300 lines of near-identical code; it cost an adapter.

Home lists the presets of every mode, above the modes themselves: a row opens a preset
and its 48dp button starts it. `RecentWorkoutRepository` keeps the last workout of each
mode in the same shape as a preset. Home offers the latest one, and a setup screen opens
with the one of its mode. Preset names are capped at 50 Unicode code points in the save dialog and again at
the `WorkoutSetupUiState.toPreset` boundary, so UI input and programmatic saves have
the same storage contract.

The mode travels as a navigation argument rather than as a destination, which is why
there are two routes rather than eight:

```
setup/{mode}?preset={preset}
session/{mode}/{total}/{first}/{second}/{third}
```

`first` and `second` carry whatever the mode needs: interval for EMOM, work and rest
for Tabata and Custom Timer, neither for AMRAP. `third` carries the set count of Custom
Timer. The names are deliberately generic, because naming them after one mode's meaning
would mislead in the others. Configuration travelling as
route arguments is also what lets the session view model read its durations from
`SavedStateHandle` and survive process recreation with no save and restore code.

`AmrapWorkoutEngine` adds no timing at all. An AMRAP is an EMOM whose interval equals
its total: one interval, ending exactly when the workout does. Building the request
that way reuses `TimerEngineImpl` wholesale, including the 3-2-1 lead-in, which then
lands on the finish rather than on a boundary, which is where an AMRAP wants it. The
one thing it suppresses is the interval-boundary cue, since that boundary and the
finish are the same instant and would otherwise beep twice.

## One answer to "what shape is this workout?"

`SessionRequest.toPlan()` derives a `WorkoutPlan`: a list of labelled `PlannedSegment`s
plus the round count. It is the only place that structure is expressed. Five places
used to derive it independently — both engines, a second pass inside the Tabata engine
that existed purely to count rounds, the round count under the setup pickers, and the
timeline preview — each carrying a comment asserting it agreed with the others. Two of
the last three releases fixed bugs that were exactly that agreement lapsing.

Boundaries live inside a segment rather than between segments. An EMOM is one
twenty-minute work block with `boundaryEveryMillis` set, not twenty one-minute blocks:
the athlete does not stop at the beep. `WorkoutPlan.pieces()` cuts it at the beeps for
drawing alone, because the strips show the rounds.

The preview is the strongest case for the plan. `PlanStrip` on Home and
`SessionProgress` in the session render the plan the
session will run rather than a reconstruction of it, so a bar that misrepresents its
own workout is no longer expressible.

Still parallel, and deliberately so: `TimerEngineImpl` and `TabataEngineImpl` remain
two timing loops rather than one. The Tabata engine now walks the plan's segments, but
the EMOM engine keeps its own boundary arithmetic, because that is the code the 3.2.1
lead-in fix landed in and it is verified on hardware. Collapsing the two loops is
deferred without a version attached; it buys nothing visible until a feature needs
segments the plan cannot already describe. Warmup and cooldown blocks, or custom
circuits with per-block labels, would be such features. Neither is planned.

The pre-start countdown is the one piece of workout shape the plan does not own.
`SessionController.runPrepareCountdown()` still runs it, and the strips leave it out. Moving it in would change
behaviour rather than preserve it — the prepare beeps deliberately do not duck other
audio, while every in-workout cue does — so it was left for a release that can carry a
behaviour change.

---

## The phase colour system

The session screen's background is the primary information channel, not decoration.
There are four states, each owning one full-bleed plate: prepare amber, work red,
rest light green, complete violet. All of them resolve in `ui/theme/PhaseTheme.kt`.

Rest is a light plate on purpose. Red and mid-green sit at nearly the same
lightness, so under deuteranopia they collapse into two similar mid-tone plates and
the signal fails. Separating them by lightness as well as hue keeps them distinct
with no colour vision at all, and it flips the on-plate text from white to ink as a
second, redundant cue.

Phase is never carried by colour alone. The plate, the uppercase label, the audio
cue, and the haptic all say the same thing. Material You dynamic colour is
deliberately disabled, because work must be red on every device.

The full specification lives in `ocho-design-system/`.

---

## Drift-free timing

Interval boundaries are absolute timestamps computed from the session start,
`startTime + N × intervalMillis`, never a sum of `delay()` calls. Each loop
iteration recalculates from the real clock, so a late or missed tick self-corrects
instead of compounding. Over a 20-minute workout that is the difference between
finishing on the minute and finishing several seconds late.

Pause works by accumulating total paused time and subtracting it:

```
effectiveElapsed = now - startTime - totalPausedMs
```

This keeps the anchoring intact across any number of pauses.

The time source is Android's elapsed realtime, not the wall clock. The device can move
the wall clock during a workout, for a network time correction or a manual change, and
elapsed realtime does not follow it.

---

## Testing and coverage

`domain/` and `data/` carry the unit tests, because they carry the logic. The GitHub
updater and its validation are covered by flavor-specific JVM tests in `app/src/testGithub/`.
Android Gradle takes the folder name from the variant, and ignores a folder with another
name, such as `githubTest`, without a warning. Compose instrumentation tests
cover Settings and Workout Setup semantics and accessibility, and CI compiles both
flavor variants. CI does not execute an emulator suite: hosted attempts had repeated
startup failures and an instrumentation failure. Local end-to-end checks use the
configured Pixel 9a AVD; on the development machine its startup can take two minutes
or more. The connected tasks and required manual release checks are in
`docs/TESTING.md`.

`./gradlew koverLogGithubDebug` prints line coverage per package. Coverage is reported and
never gated, in CI or locally. A percentage is easy to move by writing tests that
touch lines without asserting anything, so a threshold would reward exactly the tests
worth least. It is grouped by package rather than shown as one figure for the same
reason: the aggregate mixes code tested deliberately with code left untested
deliberately, and only the breakdown distinguishes them.

The exclusions in the `kover` block of `app/build.gradle.kts` decide whether the
number means anything. Composables are excluded by annotation rather than by package,
so plain logic that happens to live under `ui/`, the setup state in particular, still
counts.

---

## Contributing

Branch rules, commit conventions, the release process, and the contributor terms are in
[CONTRIBUTING.md](../CONTRIBUTING.md). Security policy: [SECURITY.md](../SECURITY.md).
