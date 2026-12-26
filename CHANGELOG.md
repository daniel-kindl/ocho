# Changelog

All notable changes to Ocho are documented here.

Format follows [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).
Versioning follows [Semantic Versioning](https://semver.org/).

---

## [Unreleased]

---

## [3.9.0] - 2026-12-26

### Added
- The home screen starts your last workout or any preset with one tap. New timers are
  below them.
- Each timer opens with the values you used last.
- A preset can be changed: open it from the home screen, and save it under its name.
- The workout screen shows the whole workout as a strip, with the time done and the
  time left, and names what comes next.
- An AMRAP counts your rounds: a large Round button adds one, and the total is on the
  final screen.

### Changed
- You set up a workout on the timer itself: large numbers on the work and rest colours,
  with plus and minus buttons. Drag a number up or down to change it faster, or tap it
  to enter the exact time.
- Tabata and EMOM are set in rounds instead of total time.
- Presets are on the home screen, for all timers together. Open one to delete it.
- New presets get shorter names, such as "Tabata 20/10".
- The website is new: you scroll through a workout, and the clock runs with you. It no
  longer loads the Google Play badge from Google.
- New README, social and Google Play images show the current app.

### Fixed
- A saved Custom preset no longer closes the app. Before, Ocho stopped each time it showed
  one, so the Custom timer did not open again.
- Stop keeps its full size and its label in landscape. The controls now sit beside
  the clock there.
- The clock is bold and fills the width of the screen. Before, it was thin and small.
- The phase label, the round count and the elapsed time are larger, and all text on a
  phase colour has a contrast of at least 4.5:1. The light work, light complete and
  dark prepare colours are slightly darker for this.
- Cards and dialogs use Ocho's green-grey instead of purple-grey.
- The status bar icons stay visible in the light theme after a workout.
- The final screen shows the time like the other screens: "1:00", not "01:00".
- "Not now" on the notification question is remembered. Before, the question came back
  at each start of the app.

### Internal
- Update Kotlin to 2.5, the build JDK to 21 and the other libraries and tools.
- A device test runs a complete workout in the real app.
- A workflow sends a release and the store images to Google Play.

---

## [3.8.0] - 2026-12-26

### Fixed
- A change of the device time during a workout, for example an automatic network
  correction, no longer skips intervals or stalls the timer.
- Rotating the phone during a workout no longer stacks up session screens. Before,
  Done had to be pressed once more for each rotation.
- Rotating the phone no longer brings back the notification question after "Not now",
  also not over a running workout.
- An update download goes on when you leave Settings. Before, leaving Settings
  canceled it. (GitHub version only.)
- A workout paused at the wrong moment no longer shows as running while its clock stands still.
- The back gesture during the pre-start countdown asks before it ends the workout.
  Before, it left the screen and the workout continued in the background.
- Music stays quiet until the finish tone is over. Before, it came back at the
  start of the tone.
- The introduction no longer flashes at each start of the app. It shows only at the
  first start.
- The notification counts down 3, 2, 1 before a workout starts. Before, it showed 0:00.

### Internal
- Update Gradle, the Android Gradle plugin, Kotlin, Compose, Hilt and the other
  libraries.
- Add a generator for captioned Play Store screenshots.

---

## [3.7.1] - 2026-09-17

 ### Security
 - Add a release-workflow provenance guard that rejects tags whose commit is not
   contained in (an ancestor of) `origin/main`.
 - Remove the Play build's Play Core in-app update runtime and updater UI. The Play
   build continues to have no `REQUEST_INSTALL_PACKAGES` permission; Google Play
   remains responsible for Play-delivered updates.
- Align the privacy policy and Play Data Safety/foreground-service preparation with
  the final offline runtime and Android/device backup behavior.

### Changed
- Reconcile root and in-app third-party notices with the production runtime
  dependency graph, bundled font/icon licences, and full applicable licence texts.
- Preserve contributor copyright while documenting the GPLv3 and future-relicensing
  terms.
- Make CI compile both flavor instrumentation tests and document the local
  Pixel_9a Android 17/API 37 release-candidate checks.
- Refresh website canonical/social metadata and add deterministic static-output
  verification. Google Play is now publicly available for the Play distribution.

---

## [3.7.0] - 2026-08-19

### Security
- Harden the GitHub updater with strict official-asset validation, persisted download
  recovery, app-owned APK cleanup, and package identity checks before installation.
- Pin GitHub Actions, reduce workflow permissions, disable checkout credentials, and
  add CodeQL coverage for workflow files.

### Internal
- Refactor Settings and Workout Setup composition into focused sections with expanded
  JVM and Compose instrumentation coverage.
- Refresh project, publishing, testing, and website documentation.

### Changed
- **Preset presentation.** Presets now use compact two-line rows with mode-aware
  summaries for EMOM, Tabata, AMRAP, and Custom Timer, while keeping the delete
  action independently accessible.
- **Preset name safety.** Preset names are capped at 50 Unicode code points with a
  live counter and safe truncation that does not split emoji or surrogate pairs.
- **Preset documentation and visuals.** README, site content, phone mockups, and
  store screenshots now reflect the current preset layout.

---


## [3.6.0] - 2026-08-16

### Added
- **Custom Timer.** Configure sets, work time, and rest time for a fixed interval
  workout, with presets and a visual timeline.
- **Two-step onboarding.** A short introduction is followed by the notification
  permission choice, with a clear progress indicator and transition animation.
- **Play and GitHub distribution variants.** The Play build is an AAB distributed
  outside Ocho; the GitHub build remains an APK with its GitHub Releases updater. The
  project site and hosted privacy policy are now part of the repository.

### Changed
- **Setup and session presentation.** Timer configuration is shared across modes,
  the Custom Timer wheel is centered, and work/rest phase values are more readable.
- **Website screenshots and phone mockups.** The project site now shows current
  Pixel 9a captures for all four modes, including Custom Timer.
- **Updater code is isolated by distribution.** The GitHub flavor retains its
  release-APK installer, while the Play flavor carries no Ocho-owned update client or
  controls. CI now tests and publishes the appropriate artifacts.
- **GitHub Pages deployment.** The site is validated and deployed by a
  least-privilege job in `pages.yml` after pushes to `main`.

---

## [3.3.1] - 2026-08-04

### Internal
- The ongoing session notification's pending intents now set their destination with
  `setClass` and pass `FLAG_IMMUTABLE` alone. Both were already explicit and immutable,
  so the notification behaves exactly as before; the rewrite is what makes that visible
  to CodeQL, which does not read Kotlin's `X::class.java` as a class literal and so took
  `Intent(context, X::class.java)` for a component-less intent

### CI
- `actions/setup-java` pinned to 5.7.0
- `github/codeql-action` excluded from Dependabot, which had started rewriting the
  floating `@v4` tag to exact patches
- CodeQL now scans `main` on push as well as `dev`. `main` is the default branch and
  so the one the security tab reports against, but it was only ever reached by the
  weekly schedule, which left an alert already fixed on `dev` showing as open for
  up to a week

---

## [3.3.0] - 2026-08-02

### Added
- **Six device-check presets, on dev builds only.** Verifying a fix by hand meant
  dialling four picker wheels to reach a 63 second EMOM, which is how a check gets
  skipped. The EMOM entries are deliberately awkward rather than realistic: an exact
  multiple of the interval, a remainder longer than the lead-in, a remainder shorter
  than it, and an interval that outlasts the workout. Those are the cases where the
  lead-in and the final numeral are decided, so they are what a regression breaks
  unheard. Nothing changes on the stable channel, where the list is empty.

### Changed
- The shape of a workout — how many rounds, how long each one runs, what follows
  what — is now worked out in one place and read everywhere else. Five parts of the
  app used to figure it out separately: each engine, a second pass inside the Tabata
  engine just to count rounds, the round count under the setup pickers, and the
  preview bar. Every copy carried a comment promising it matched the others.

  Nothing about using the app changes, and the timing itself was not touched. What
  changes is that the bar you see before starting is now the same plan the session
  runs, so the two can no longer drift apart — which is the bug class that produced
  the last two releases' fixes.

---

## [3.2.1] - 2026-08-02

### Fixed
- **An EMOM whose total is not a multiple of its interval finished unannounced.** A 65
  second workout at 20 second intervals spent its last five seconds counting toward a
  boundary at 80 seconds that never arrived: the numeral read 0:15 as the workout ended,
  and there was no 3-2-1 before it. The lead-in and the numeral now count toward
  whichever comes first, the next interval or the end of the workout.

  Two related cases move with it, both reachable because the setup screen warns about an
  interval longer than the workout but still allows it. A 5 second interval on a 3 second
  workout used to fire a lone countdown beep with no 2 and no 1, and is now silent. A 10
  second interval on a 5 second workout was silent, and now gets a full lead-in. A final
  stretch of three seconds or less stays silent, as any stretch at or below the lead-in
  does.

---

## [3.2.0] - 2026-08-02

### Added
- **AMRAP**: as many rounds as possible. One unbroken block with no interval beeps,
  counting down to the finish with the same 3-2-1 lead-in as the other modes. The
  round counter is omitted rather than shown as zero, since the rounds are whatever
  you manage and the app has no way to know.

### Changed
- **Saved presets are gone.** All of them, in both modes. There is now one preset
  format shared by every mode, and the old EMOM and Tabata presets cannot be read in
  it. Nothing else on the device is affected, and saving a preset again works as
  before.
- One setup screen and one session screen now serve every mode, replacing the
  separate EMOM and Tabata copies of each. Nothing about using the app changes; this
  is what made AMRAP cost an afternoon rather than a week, and it is why the next
  mode will cost less again.
- Coverage is measured in CI and reported per package, never gated on. CodeQL scans
  every push and pull request to `dev`, plus weekly.

### Fixed
- **The completion screen reported the workout a second short.** A 10 second workout
  finished showing 9. The summary was reading the last screen refresh rather than the
  end of the workout, and the two are up to a tenth of a second apart, which is
  enough to lose a whole second once the display rounds down. Every mode was
  affected, and always had been: a 20 minute EMOM said 19:59.

  A Tabata whose final phase runs past the total now reports the longer, true figure.
  A 1:30 workout of 40s work and 20s rest says 1:40, because that is how long it ran.
  Phases are never cut short, so that is not an error.
- Releases are now assembled as drafts before publishing. GitHub began making
  published releases immutable, which meant a release could be created with its
  downloads missing.

---

## [3.1.0] - 2026-08-01

### Added
- **Workouts now survive a locked screen and a backgrounded app.** This was the one
  failure that actually ruined a session. Previously the timer only kept time while
  the app was in the foreground: press the power button or switch to a music app,
  and the clock silently fell behind while interval beeps went missing.

  Two separate things were wrong, and both had to be fixed. A foreground service
  stops Android freezing or killing the process. A partial wake lock stops the CPU
  sleeping, which is what stalled the engine's timing between beeps. A foreground
  service alone does not prevent that, which is why this is one release rather than
  two.
- **An ongoing notification** showing the phase, round and remaining time, with
  pause, resume and stop controls, so a session can be driven from the lock screen
  without reopening the app. Tapping it returns you to the running workout.
- **Countdown beeps**: the last three seconds before each interval or phase change
  tick down, using a shorter, quieter tone than the boundary itself. They have their
  own setting, since opinion on them divides sharply, and the sound switch silences
  them along with everything else.
- **Music now ducks for cues** instead of drowning them. Audio focus is held across
  a burst, so a three-second lead-in and the beep that follows read as one dip
  rather than four, and music returns between intervals.
- The dev build's launcher icon is amber, so it is distinguishable at a glance from
  the stable app sitting next to it.

### Changed
- A session no longer belongs to the screen that started it. It lives in a singleton
  on its own scope, which is what allows it to outlive the screen at all, and the
  session view models became observers.
- Toolchain upgraded: AGP 9.3.1, Gradle 9.6.1, Kotlin 2.4.10, Hilt 2.60.1, Compose
  BOM 2026.06.01, compileSdk 37, targetSdk 36. These were not separable. Hilt 2.60.1
  refuses to apply below AGP 9, and the newer AndroidX libraries then require a
  compile SDK that AGP 8 could not provide.
- Release and prerelease downloads now carry a SHA-256 checksum and a GitHub build
  provenance attestation. `SECURITY.md` explains what each does and does not prove.
- Documentation split by audience: `README.md` is for installing and using Ocho,
  with build instructions and internals moved to `docs/ARCHITECTURE.md`.

### Fixed
- Notification permission is requested when a session starts rather than at launch,
  and denying it costs only the notification. Timing stays exact.
- An unsafe cast of the Compose context to an `Activity`, replaced with
  `LocalActivity`.

---

## [3.0.0] - 2026-08-01

### Breaking: you must reinstall

The app is now **Ocho**, and its `applicationId` changed from `com.emomtimer` to
`dev.danielkindl.ocho`. Android treats that as a different app, so:

- **This build installs alongside DK Timer rather than upgrading it.** You will
  briefly have two icons.
- **Saved presets and settings do not carry over.** Note anything you want to keep
  before switching; there is no migration.
- Uninstall DK Timer once Ocho is working. The old install will not receive further
  updates.

This is the last time a rename will force a reinstall: the new `applicationId` is
derived from a domain rather than the product name, so future renames are cosmetic.

### Added
- **A new visual system, built around the session screen's background colour.** The
  timer has four states and each owns one full-bleed plate: prepare amber, work red,
  rest light green, complete violet. The colour answers "what am I doing right now"
  from across a room, before any text is read.
- **Work and rest now differ by lightness, not just hue.** Red and mid-green sit at
  nearly the same lightness, so under deuteranopia they converged into two similar
  plates and the app's main signal failed for roughly 8% of men. Rest moved to a
  light plate, which also flips the text from white to ink as a second, redundant
  cue. Across a workout this reads as a light–dark–light–dark rhythm that is
  catchable in peripheral vision.
- **Run timeline** on both setup screens: a proportional preview of the configured
  workout in the same phase colours the session will use, so its shape is visible
  before starting.
- **Dev update channel.** Every push to `dev` publishes a prerelease that installs
  as *Ocho Dev*, alongside the stable app and with its own data. Lets changes be
  tested on a real device before they reach `main`. The channels cannot see each
  other: stable reads `releases/latest`, which excludes prereleases by definition.
- `SemVer` now parses and orders prerelease versions per SemVer 2.0.0 §11, and
  discards build metadata per §10.
- Dependabot for Gradle and GitHub Actions, and a security policy documenting the
  APK self-update flow.
- **A licence.** Ocho is now GPL-3.0. It previously had none, which under copyright
  law meant all rights reserved by default, so nobody could legally build it and
  nothing stated whether that was deliberate. Daniel Kindl remains sole copyright
  holder; the name, wordmark and numeral-8 icon are excluded from the GPL grant.
- **Third-party licence notices**, in `THIRD-PARTY-NOTICES.md` and readable in the
  app under Settings, then Licences. This closes an obligation the app was not
  meeting: the APK embeds three SIL OFL 1.1 fonts and Lucide's ISC icons, and both
  licences require their notices to accompany every copy. The XML comments
  crediting Lucide did not count, since AAPT compiles vector XML to binary and
  strips them.
- Contributor terms in `CONTRIBUTING.md`. Contributions are accepted under GPL-3.0
  plus a licence grant permitting relicensing, so that a merged pull request cannot
  permanently foreclose commercial licensing.

### Fixed
- **In-app updates were broken in 2.3.0.** The app polled `daniel-kindl/dk-timer`,
  which does not exist, so every check returned a 404. The repository is now read
  from `BuildConfig` and cannot drift from the real one again.
- `ApkInstaller` called an API 31 method from a helper whose version guard lived in
  its caller. The code was already safe; the contract is now declared.
- `UpdateViewModel` held a `Context` only to read its own version name.
- `SessionProgressBar` defaulted its modifier to `Modifier.fillMaxWidth()`, which
  any caller-supplied modifier would have silently discarded.
- Release notes linked to the wrong comparison range, and releases were still named
  "EMOM Timer".

### Changed
- Renamed throughout: display name, `applicationId`, Kotlin package, repository,
  and every stale "EMOM Timer" / "DK Timer" string.
- **The launcher icon is now the numeral 8**, set in type on brand green, replacing
  the stopwatch.
- The clock is set in Space Grotesk at 76sp with tabular figures, so the digits stop
  shifting width as it counts down.
- All icons come from Lucide. The app previously mixed a filled icon set with the
  new stroked one, which the design system explicitly forbids.
- Copy follows the new voice: sentence case, buttons as verbs, no emoji, and empty
  states that describe the trigger — "Presets appear here after you save a workout"
  rather than "no presets".
- The build now fails on warnings — Kotlin, detekt, and Android Lint. Three lint
  checks that report on the environment rather than the code are excluded.
- Every public declaration in `src/main` requires KDoc, enforced by detekt. 265
  were added, recording why decisions were made rather than restating the code.

---

## [2.3.0] - 2026-07-30

### Changed
- **DK Timer brand design**: adopted the new visual identity across the app —
  a stopwatch launcher icon on brand green, a green/graphite-neutral/red
  color palette driving the light and dark themes, and a three-typeface
  system (Space Grotesk for the dominant countdown numeral, JetBrains Mono
  for computed values like round counts and elapsed time, IBM Plex Sans for
  general UI text)
- Tabata's phase-transition color swap now uses the brand palette, runs on a
  340ms ease-in-out curve, and respects the system's reduced-motion setting
- Preset empty state now reads "Save a configuration above to see it here."

### Internal
- Added test coverage for the highest-value gaps: engine pause/resume and
  degenerate-duration handling, setup UI state, preset persistence, and the
  entire update-flow state machine
- Removed ~300+ duplicated lines between EMOM and Tabata via shared helpers
  (`DurationFormat`, `JsonListDataStore`, `core/format/SessionFormatting`) and
  shared composables (`ExitConfirmDialog`, `SessionProgressBar`, preset
  save/delete dialogs, `SessionLifecycleScaffold`)
- Removed the remaining `@Suppress("DEPRECATION")` sites for the old
  `LinearProgressIndicator` overload

---

## [2.2.0] - 2026-07-30

### Added
- **Pre-start countdown**: EMOM and Tabata sessions now count down 3-2-1
  before the first interval begins, giving you time to get into position
- **Progress bar**: both session screens now show an overall progress bar
  alongside the elapsed time
- **Tabata round counter**: the Tabata session screen now shows "ROUND X / Y",
  matching EMOM
- **Exit confirmation**: leaving an in-progress session (back gesture or the
  STOP button) now asks for confirmation instead of exiting immediately
- **Completion summary**: finishing a workout now shows a "Workout Complete!"
  recap with total time instead of navigating away instantly

---

## [2.1.0] - 2026-07-30

### Added
- **In-app updates**: the app now checks GitHub for new releases on startup and
  surfaces available updates in the Settings screen with release notes
- Downloads updates via Android's `DownloadManager` with progress tracking, then
  installs via `PackageInstaller` (Android 12+) or an intent-based fallback on
  older versions, handling the "install unknown apps" permission flow as needed

---

## [2.0.1] - 2026-07-29

### Fixed
- **Audio**: synchronized `ToneAudioPlayer`'s `ToneGenerator` lifecycle so concurrent
  release/recreate from independent session ViewModels can no longer race
- **Session**: scoped the keep-screen-on flag to active EMOM/Tabata session screens
  instead of the whole app, removing unnecessary battery drain on Home/Setup/Settings
- **Tabata engine**: restructured the main timing loop to resolve a detekt readability
  finding, with no change to the drift-free timing behavior

### Refactored
- Extracted a shared `FeedbackTrigger` used by both `SessionViewModel` and
  `TabataSessionViewModel`, eliminating duplicated settings-gated sound/vibration logic

### CI
- Conventional Commits are now enforced via a local hook and a PR check
- The release workflow validates SemVer tag/version consistency and builds a signed
  release APK instead of a debug build

---

## [2.0.0] - 2026-05-06

### Added
- **Tabata timer**: configure total duration, work interval, and rest interval; automatic
  work/rest phase alternation with distinct high/low audio beeps per phase
- **Full-screen phase backgrounds**: animated red (work) / green (rest) background in
  Tabata session; colours dim when paused
- **Tabata presets**: save, name, load, and delete Tabata configurations, mirroring
  the EMOM preset system
- **HomeScreen**: new app entry point with EMOM and Tabata timer cards; settings ⚙
  icon moved here from the setup screen
- **Drum-roll wheel pickers**: replaced +/− steppers with infinite-scroll snap pickers
  for all mm:ss duration fields
- **Shared `PresetsSection` component**: generic chip row used by both EMOM and Tabata
  setup screens, eliminating duplicate code
- **11 unit tests** covering Tabata engine accuracy, phase transitions, pause/resume,
  and edge cases

### Changed
- App renamed from **EMOM Timer** to **DK Timer**
- EMOM setup screen: Settings icon replaced with a back-arrow; title shortened to "EMOM"
- Both setup screens now fit within the visible viewport (no scrolling required)
- Settings descriptions updated to say "each timer event" (applies to both timers)
- Complete Material 3 typography scale defined (all 15 slots); explicit weights throughout

### Refactored
- Extracted `AbstractPausableEngine` base class — shared by `TimerEngineImpl` and
  `TabataEngineImpl`, eliminating duplicated pause/resume logic
- `SessionStatus` moved from `SessionViewModel` to `domain/model/` so both timer
  view models can reference it without UI coupling

---

## [1.0.0] - 2026-05-05

### Added
- Initial project setup with MVVM + Clean Architecture
- Drift-free timer engine based on system clock anchoring
- Setup screen with mm:ss duration pickers
- Active session screen with round counter and countdown
- Settings screen with sound and vibration toggles
- ToneGenerator audio using STREAM_ALARM (ignores silent mode)
- Vibration feedback on intervals and workout completion
- FLAG_KEEP_SCREEN_ON during sessions
- GitHub Actions CI/CD pipeline (dev CI + tagged release APK)
- Unit tests covering timer accuracy and edge cases
- Preset system: save, name, load, and delete workout configurations
- Pause/resume support with drift-free accuracy preserved across pauses
- App info section in Settings (version, author with website link)

---

[Unreleased]: https://github.com/daniel-kindl/ocho/compare/v3.9.0...HEAD
[3.9.0]: https://github.com/daniel-kindl/ocho/compare/v3.8.0...v3.9.0
[3.8.0]: https://github.com/daniel-kindl/ocho/compare/v3.7.1...v3.8.0
[3.7.1]: https://github.com/daniel-kindl/ocho/compare/v3.7.0...v3.7.1
[3.7.0]: https://github.com/daniel-kindl/ocho/compare/v3.6.0...v3.7.0
[3.6.1]: https://github.com/daniel-kindl/ocho/compare/v3.6.0...v3.6.1
[3.6.0]: https://github.com/daniel-kindl/ocho/compare/v3.5.0...v3.6.0
[3.3.1]: https://github.com/daniel-kindl/ocho/compare/v3.3.0...v3.3.1
[3.3.0]: https://github.com/daniel-kindl/ocho/compare/v3.2.1...v3.3.0
[3.2.1]: https://github.com/daniel-kindl/ocho/compare/v3.2.0...v3.2.1
[3.2.0]: https://github.com/daniel-kindl/ocho/compare/v3.1.0...v3.2.0
[3.1.0]: https://github.com/daniel-kindl/ocho/compare/v3.0.0...v3.1.0
[3.0.0]: https://github.com/daniel-kindl/ocho/compare/v2.3.0...v3.0.0
[2.3.0]: https://github.com/daniel-kindl/ocho/compare/v2.2.0...v2.3.0
[2.2.0]: https://github.com/daniel-kindl/ocho/compare/v2.1.0...v2.2.0
[2.1.0]: https://github.com/daniel-kindl/ocho/compare/v2.0.1...v2.1.0
[2.0.1]: https://github.com/daniel-kindl/ocho/compare/v2.0.0...v2.0.1
[2.0.0]: https://github.com/daniel-kindl/ocho/compare/v1.0.0...v2.0.0
[1.0.0]: https://github.com/daniel-kindl/ocho/releases/tag/v1.0.0
