# Publishing Ocho

This document describes the reproducible release variants and the GitHub Pages site.
The commands below are run from the repository root with JDK 21:

```bash
./gradlew check
./gradlew testGithubDebugUnitTest testPlayDebugUnitTest
./gradlew lintPlayRelease
./gradlew lintGithubRelease
./gradlew bundlePlayRelease
./gradlew assembleGithubRelease
```

## Distribution variants

The `distribution` flavor dimension contains `play` and `github`. Release version name
and version code are defined in `app/build.gradle.kts`; release tags must match the
version name and version codes must increase for every published update.

The 2026-08-29 release-candidate calculation found `v3.7.0` to be the latest public
stable tag, with no `feat` or breaking-change commit since it. The known Play
candidate artifact was produced by successful Dev CI run [#115](https://github.com/daniel-kindl/ocho/actions/runs/32275637900)
from source `a90a4d0` and declared `versionCode 16`. That release therefore used
`versionName 3.7.1` and `versionCode 17`. Re-query the Play Console immediately
before any future upload and raise the code if a newer artifact is already present.

The 2026-12-26 releases use `versionName 3.8.0` with `versionCode 18`, and `versionName 3.9.0`
with `versionCode 19`. Google Play goes from 3.7.1 to 3.9.0.

The flavor/build-type application IDs are:

| Variant family | Application ID |
| --- | --- |
| `playDebug`, `githubDebug` | `dev.danielkindl.ocho.debug` |
| `playDev`, `githubDev` | `dev.danielkindl.ocho.dev` |
| `playRelease`, `githubRelease` | `dev.danielkindl.ocho` |

| Variant | Task | Artifact | Channel behavior |
| --- | --- | --- | --- |
| Play release | `bundlePlayRelease` | `app/build/outputs/bundle/playRelease/app-play-release.aab` | Google Play upload; updates managed outside Ocho |
| GitHub release | `assembleGithubRelease` | `app/build/outputs/apk/github/release/app-github-release.apk` | Manual GitHub Release APK; retains self-updater |

The AAB is not directly installable. The GitHub artifact is an APK because GitHub
users install it manually.

The exact source revision producing an artifact is recorded with:

```bash
git rev-parse HEAD
git status --short
```

Release automation should include that revision in release notes or an accompanying
build record. The public repository contains the source sets and Gradle configuration
for both variants.

## Stable-branch provenance

The protected `main` branch is the stable release line. A stable tag is valid only
when its commit is contained in (is an ancestor of) the current `origin/main`; the release workflow
fetches `main` and checks this with `git merge-base --is-ancestor` before setting up
Java, running Gradle, signing, or publishing anything. This prevents a tag created
on an unrelated branch from bypassing the stable review path.

The published `v3.7.0` tag is immutable and remains the historical release point.
Synchronising stable history means bringing the tagged commit and its history (its
ancestors) into `main`,
never moving or recreating the tag. The provenance guard is intentionally tested in
the workflow with a tag ahead of `main` (rejected), a tag contained in an updated
`main` (accepted), and an unrelated commit (rejected).

**Merge method requirement:** merge the stable-history PR with **Create a merge
commit**. Do not squash-merge or rebase-merge it. The original `v3.7.0` commit must
remain an ancestor of `main`.

## Signing and update compatibility

The stable GitHub app keeps the existing application ID and must continue to be
signed with the existing GitHub release key. CI reads `KEYSTORE_FILE`,
`KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`; the keystore and
`keystore.properties` are local/secret inputs and must never be committed.

For a first Play listing, configure Play App Signing deliberately. If Google uses a
different app-signing certificate from the existing GitHub release key, Android will
not allow a Play-installed app to be updated by the GitHub APK, or a GitHub-installed
app to be updated by the Play app; users would need to uninstall before changing
channels. If channel migration is required, the maintainer must either use compatible
signing material where Play permits it or make and announce a separate package-ID
decision before publishing. This change does not silently change the package ID or
signing strategy.

Do not distribute Play-signed artifacts through GitHub. Keep the GitHub release APK
and its updater pointed at the manually published GitHub release APKs.

## Manifest and artifact checks

Merged manifests are available after a release build at:

```text
app/build/intermediates/merged_manifest/playRelease/processPlayReleaseMainManifest/AndroidManifest.xml
app/build/intermediates/merged_manifest/githubRelease/processGithubReleaseMainManifest/AndroidManifest.xml
```

The Play manifest must not contain `REQUEST_INSTALL_PACKAGES`, the GitHub updater's
`FileProvider`, `InstallResultReceiver`, or GitHub updater metadata/components. The
Play source set contains no updater runtime or update UI. The GitHub manifest intentionally contains
`INTERNET`, `REQUEST_INSTALL_PACKAGES`, `FileProvider`, and
`InstallResultReceiver`; its GitHub Settings implementation contains the existing
check/download/install flow.

Useful checks include:

```bash
grep -E 'REQUEST_INSTALL_PACKAGES|FileProvider|InstallResultReceiver|data.update|INTERNET' \
  app/build/intermediates/merged_manifest/playRelease/processPlayReleaseMainManifest/AndroidManifest.xml

apkanalyzer manifest permissions app/build/outputs/apk/github/release/app-github-release.apk
apksigner verify --verbose app/build/outputs/apk/github/release/app-github-release.apk
```

The Play grep should produce no output. Inspect the AAB with `bundletool` or unzip
its base module and inspect `manifest/AndroidManifest.xml`; the same permission and
component absence must hold there. The release builds are non-debuggable, use R8,
and use resource shrinking. Mapping files are produced under
`app/build/outputs/mapping/playRelease/` and `app/build/outputs/mapping/githubRelease/`
and should be retained privately with crash reports as appropriate.

No automatic protection, installer check or anti-tamper mechanism is configured. Normal AAB packaging, R8, resource shrinking, AAPT2, and Play App
Signing are compatible build/distribution tools and do not change Ocho's license.

## GPLv3 and third-party compliance

Both the Play AAB and GitHub APK are built from the publicly available GPLv3 source
in this repository. Ocho's own source remains under GNU GPLv3; `LICENSE`, copyright,
warranty, commercial-licensing/trademark wording, the in-app Settings → Licences
screen, and `THIRD-PARTY-NOTICES.md` remain part of the project. Third-party fonts,
icons, and libraries retain their separate licenses and are not relicensed as GPLv3.

The Play and GitHub builds are alternative distributions of the same GPLv3 project.
Google build and packaging tools do not impose a proprietary license on Ocho. Do not
add a no-redistribution EULA or other restriction to either build. Google Play
Automatic Protection, installer checks, anti-tamper protection, and similar features
that prevent modification or redistribution must remain disabled for this GPL build.

The Play flavor has no Ocho-owned updater dependency or runtime. Google Play controls
updates outside the application. The GitHub flavor retains its existing updater and
platform-only installation dependencies.

## Google Play release (approval required)

A push, a merge or a tag never sends anything to Google Play. The release workflow only
keeps the Play AAB as an artifact, for 14 days. Two workflows can upload, and both need a
manual start and the approval of the maintainer in the `play-upload` environment.

**Play release** sends a published release to production:

1. Update `docs/play-store/release-notes.txt`, `description.txt`, `video.txt` and the images in
   `docs/play-store/`.
2. Release the version on GitHub, and bring the release into `dev`.
3. Start **Play release** from the `dev` branch with the version, such as `3.10.0`.
   It works for releases after 3.9.0: older tags have no `description.txt` and `video.txt`, so
   the job stops before it sends anything. Change the listing of 3.9.0 by hand in Play Console.
   `completed` releases it to all users after the review by Google. `draft` leaves the
   last step to you in Play Console.
4. Approve the waiting job.
5. Read its last line. When it says that the release is not in review yet, open Play Console,
   Publishing overview, and send the changes for review. Google Play asks for this, for
   example, after it rejected an earlier change.

It uploads the AAB that the release workflow built for the tag, with the release notes, the
description, the video link and the store images of that tag, for the default language (`tools/play-release.mjs`). It is one
edit, so a failure before the last request changes nothing in the store. If the job says that
the commit gave no clear answer, look in Play Console before you start it again. Keep Google Play Automatic Protection, installer checks,
anti-tamper and similar restrictions disabled.

**Dev CI**, started from the `dev` branch with the exact API track name of the
Closed-testing track, uploads a test candidate and keeps the
matching APK as a GitHub Actions artifact.

## GitHub Releases

The existing release workflow continues to publish the GitHub APK manually through a
draft GitHub Release. It validates the tag, runs both flavor unit-test suites, signs
`assembleGithubRelease` with CI-provided secrets, computes a checksum, publishes
build provenance, and publishes the APK. It does not publish to Google Play.

The ordinary push-based `dev` CI continues to publish the separate GitHub
development APK channel using `assembleGithubDev -PdevBuildNumber=<run number>`.
The manual Play candidate path uses the stable-package `playRelease` and
`githubRelease` variants so their versions match the production artifacts.

## GitHub Pages

The static site is an Astro project under `website/`. Preview it locally with:

```bash
cd website
npm ci
npm run dev
```

The production build can be generated with:

```bash
npm run build
```

Then open the development URL shown by Astro. The expected project Pages URL is:

`https://daniel-kindl.github.io/ocho/`

The `pages.yml` workflow validates website changes in pull requests and builds and
deploys `website/dist/` after every push to `main`. The Android release workflow does
not deploy the website. In
repository settings, the maintainer must enable Pages with **Source: GitHub Actions**
if it is not already enabled. The workflow cannot change that repository setting.
The website shows screens of the app, so a website change that shows a new feature goes
to `main` with the release of that feature.

Before treating the website as production-ready, perform the deployed-site check in
[docs/WEBSITE_DEPLOYMENT.md](WEBSITE_DEPLOYMENT.md). A clean request on 2026-08-29
observed a Cloudflare Insights beacon outside the repository, but a later clean curl
recheck found no beacon. Recheck both public pages after deployment; if the beacon is
reproduced, identify and remediate the hosting-level injection or make an explicit
policy decision before release because the privacy policy promises no analytics or
advertising.

The final Play Console foreground-service and Data Safety actions are tracked in
[docs/PLAY_COMPLIANCE.md](PLAY_COMPLIANCE.md). That checklist must be rerun against
the final signed AAB before a closed-test submission.
