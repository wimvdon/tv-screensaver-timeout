# Decision log

Newest first. Add an entry for every notable choice: what was decided, why, and what was rejected.

## 2026-12-04: The look: two columns, a header card, a pill and grouped tiles

The owner prefers the look of the Assistant app's settings (grouped rounded tiles on a tone above
the background, a bold title, a coloured pill for the main switch, an illustrated header) and asked
for it in this app too, so his apps look like one family. He approved mockups of the main screen
and the setup state before the code was written. It is adapted to a TV instead of copied from a
phone: two columns that fit a 16:9 screen without scrolling (the app's name, header card, pill and
version on the left; the choices on the right), always dark, and the remote's focus as the only
filled primary colour on the screen. `docs/design.md` has the details. The screen keeps the same
texts and actions; one string was added (the label above the large time in the header card).
With text larger than 1.3× the columns become one scrolling column, because a TV can't scroll to
something that takes no focus. No new dependency: TV Material's `ListItem`, `Surface` and `Button`
with this app's colours and shapes (`ui/theme/Tiles.kt`). The emulator flows gained checks for
moving between the columns. Rejected: the phone layout as it is (one long centred list wastes a
TV's width and hides the switch below the choices), a card per row with its own outline (noisier
at a distance than tiles that share a group), and a different accent for the selected choice (two
filled colours compete with the focus).

## 2026-12-04: No shared DESIGN.md; this app's decisions stay in this app

`DESIGN.md` was a copy of design rules shared with the sibling apps, and choices made while
working on one app ended up as rules for all of them without the owner noticing. It is removed.
This app's own design choices are in `docs/design.md`; everything else follows Material 3 (the
`material-design-3-ui` skill). `CLAUDE.md` gained "Decisions stay in this repository": a choice
made for this app is never copied into the template or another app, or written down as a rule
for all apps, unless the owner asks for exactly that. The shared wording table moved into
`CLAUDE.md`. Rejected: keeping a shared design file (it turned one app's choices into rules for
every app).

## 2026-12-03: Emulator tests on an Android TV emulator, started by hand

The same check the Android template and Planner got (`.github/workflows/emulator.yml`,
`docs/testing.md`, "Emulator tests"): the debug APK on an Android 14 TV emulator (`android-tv`,
1080p), driven the way a remote does it with `adb` D-pad key events, and read with `uiautomator`
(`scripts/emulator_ui.py`, tested in `scripts/tests/`, with a `focused` command for "which item has
the focus", since a TV app has no taps). It covers the one thing this app can only show on a
device: the permission step. The flows give the "modify system settings" permission with the same
`appops` command the setup screen shows, then read Android's real screen-off timeout back with
`settings get system screen_off_timeout`, so "Keep this setting" and "Restore" are checked by what
they do to the TV, not only by what they show. Every step keeps a screenshot; the results are
pushed to the branch `emulator-results/<branch>` so they can be read on GitHub without downloading
anything. The owner chose to run it only by hand (Actions → Run workflow, or a session starts it),
not on every pull request: a run takes 10 to 15 minutes and most changes don't need a device, so it
is not a required status check. No new dependency. Rejected: instrumented or Compose UI tests (they
need AndroidX Test and the TV test libraries, and are harder for the owner to read than a page of
screenshots), Firebase Test Lab (an account, a service key and costs), and running it on every pull
request (slower pull requests for changes that don't need it).

## 2026-11-22: Icons: same padding in every app, white background, white details; colour scheme follows the icon

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

Part of the owner's approved icon redesign for all apps (`DESIGN.md` "Icons"). The crescent now
sits in a group that centres it and puts its furthest point 26.3 from the middle of the 108 canvas,
the same as every other app. The adaptive-icon background is plain white instead of the soft violet
plate, and the TV banner is white with the moon at the same proportion (furthest point at 48.7% of
the banner's half height, no tinted plate). The monochrome layer has the same padding. The moon has
no inner detail, so nothing turns white. The app has no logo or icon-on-a-plate inside its
screens (the setup lock sits in a theme-coloured circle that is not the app icon). The colour
scheme already followed the icon (seed `#7C4DFF`, the gradient's middle stop), so the dark tonal
scheme in `Theme.kt` is unchanged. Supersedes the violet plate entry below.

## 2026-11-22: The icon is just the moon, on a soft violet plate

Part of making all of the owner's app icons one family. The owner asked for a simpler icon: the
sparkle is gone and the crescent stands alone, a little smaller so it sits well inside the safe
zone. The white background becomes a soft plate in the app's own violet (`#F2EDFF` → `#E5DBFF`).
The TV banner follows: the gradient crescent on that plate instead of a white crescent on the
dark gradient. Rejected: the moon with a small star beside it (busier, and the star is too small
to read on a TV launcher) and a transparent background (Android always fills the mask).

## 2026-11-15: Screensaver Timeout is a TV-only app with TV Material and two permissions

The app's only job is on Philips Google TVs: keep Android's screen-off timeout shorter than the
two minutes after which Philips starts its own screensaver. Decisions:

- **TV only:** `android.software.leanback` is required and the only launcher entry is the TV
  launcher (`LEANBACK_LAUNCHER`), with a 320 × 180 banner. There is no phone UI to maintain.
- **TV Material (`androidx.tv:tv-material`)**, agreed with the owner: Material 3's components
  barely show which item the remote has focused. TV Favorites uses the same library. The screen is
  always dark with a fixed palette (no Theme or Dynamic color settings: TVs are dark and Google TV
  has no wallpaper colours).
- **Permissions, agreed with the owner:** `WRITE_SETTINGS` to change the timeout (TVs hide the
  screen to grant it, so it is granted once with `adb shell appops set … WRITE_SETTINGS allow`)
  and `RECEIVE_BOOT_COMPLETED` to set it again after a restart.
- **No running service:** a JobScheduler content-trigger job on the setting puts the value back
  when the TV changes it, plus a check 90 seconds after boot. Rejected: a foreground service with
  a `ContentObserver` (a permanent notification and battery use for a setting that rarely changes)
  and only reapplying at boot (Philips firmware can reset the value later).
- **Nothing is backed up:** the settings only work after the permission step on this TV, so they
  live in a device-only DataStore file (`device_state`).
- **minSdk stays 31:** Philips Google TVs run Android 12 or later.

## 2026-11-01: Claude Code sessions don't build the APK before pushing

Sessions ran `./gradlew testDebugUnitTest lintDebug assembleDebug` before every push, and CI then
runs the same and more. The APK built in the session was never used: the owner installs the one
from CI. Sessions now run only the unit tests and lint, which catch nearly every problem and
compile the app's code and resources. CI still builds the debug and release APKs, so a packaging
problem still turns the pull request red. Rejected: no local checks at all (every test or lint
failure would then cost a CI round trip).

## 2026-10-17: Design review across the apps: one way to reorder, readable widths, shared wording

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

A Material 3 review of every app built from this template found the same things done in different ways. Lists in the user's own order used four controls (drag handles, a long press, chevrons and arrows), even within one app; navigation bars mixed filled and outlined icons differently; most lists stretched across tablets although `DESIGN.md` asked for about 640dp; English said "Log out" next to "Sign in" and "Dismiss" where other apps said "Close"; and one app removed a workspace (with its presets) without asking. New shared rules in `DESIGN.md`: "Reordering" (a drag handle at the end of the row, `Reorder.kt`; a long press only for grids of cards), filled selected and outlined unselected navigation icons, `Modifier.readableWidth()` (`Layout.kt`), and wording for Close, Done, Sign out, Reorder and Move up / Move down. The two new kit files are copied into every app (Snoozer, without lists, takes only `Layout.kt`). The template now ships the same six languages as the apps. Rejected: up and down arrows for short lists (easier to build, but a second way to do the same thing) and a long press on list rows (hidden: nothing on screen says the row can move).

## 2026-10-17: Help text only where the screen doesn't speak for itself

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

The owner found the apps over-explanatory. A scan of every hint, summary and help paragraph removed text that restated a label, described standard controls (drag handles, tapping a row) or explained the app's design, and shortened the rest to what the screen can't show: consequences, where data goes, unfamiliar terms. `DESIGN.md` ("Wording") now says so, and the Dynamic color supporting text is one shared phrase without the app's colour name. Rejected: removing all help text (consequences and privacy notes are information, not decoration) and tooltips or info buttons instead (hidden text people rarely open, and more to translate).

## 2026-10-16: One empty state for every app, setup as a full-screen state

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

A second Material 3 audit found empty screens drawn three different ways: an icon in a tinted circle with a title (Tracker for Simkl), a title and text whose icon didn't show (RSS Reader), and a grey icon with one line of text (Noter for Notion). Apps that can't work until something is set up showed it differently too: Time Tracker for Notion put a small banner above a disabled timer, Noter filled the screen, Snoozer did both. Material 3 asks an empty state to say what it means and offer the next useful step, so the shared kit gained `ui/theme/EmptyState.kt` and `DESIGN.md` a section "Empty and setup states": one centred layout for empty, no-result, failed and setup-needed screens, with setup-needed replacing the screen's content. The same audit added two smaller rules: button labels name the action in as few words as possible ("Gezien", not "Markeren als gezien"), and rows that scroll sideways keep one height. Rejected: illustrations per screen (more to draw and translate for each app, and Material 3 warns against decoration that hides the next step) and keeping the banner for setup (easy to miss, and it leaves a screen full of controls that do nothing).

## 2026-10-16: Settings are one list; top-level navigation is a docked bar

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

An audit of the apps against Material 3 found two structural problems. Settings were a stack of collapsed cards, so even a single switch took two taps to find and every section was boxed in a card, which Material 3 lists as an anti-pattern. Settings are now one list grouped by section headers, with `ListItem` rows (switches apply at once) and only setup instructions folded away (`SettingsKit.kt`: `SettingsSection`, `SwitchSetting`, `SettingItem`, `ExpandableSetting`, `SettingsBlock`). Some apps put their top-level sections in a floating pill bar; Material 3 Expressive reserves floating toolbars for actions on the current screen, and keeps the navigation bar docked for destinations, so the shared rules now require the docked `NavigationBar`. `DESIGN.md` gained a "Navigation and structure" section. Rejected: a settings home page that links to sub-pages (more taps for apps with a handful of settings) and keeping the collapsible cards with everything expanded (still a card per section).

## 2026-10-15: Android's backup copies settings only, from an allow list

Users expect their settings back after a reset or on a new phone, and Android does that for free with its own backup (Google account) and phone-to-phone transfer. The template now lists exactly one file, the DataStore `backed_up_settings`, in `data_extraction_rules.xml`; everything else stays on the phone. An allow list means a file added later (a sign-in token, device state) is never backed up by accident, and `BackupRulesTest` fails if the rules drift. Rules for what goes where are in `docs/architecture.md`, "Backup". Rejected: backing up everything with exclusions (one forgotten exclusion leaks a token into the backup), switching backup off (users lose their settings) and our own backup to Google Drive (needs network access, sign-in and more code for what Android already does).

## 2026-10-15: Phone testing doesn't block merging

The owner can't review code and can't always test a pull request on the device right away, so pull requests waited for a manual test that adds little over CI. Green CI (unit tests, lint, builds) is now enough to merge; the owner tests afterwards with the steps from the pull request and always before a release, and problems are fixed in a new pull request. Merging to `main` does not reach users: releases stay manual. Rejected: keeping the phone test as a merge gate (pull requests pile up and go stale).

## 2026-10-15: Code is "all rights reserved" by default

Without a `LICENSE` file the legal default is already all rights reserved, but that isn't visible and is easy to misread for a public repository. The template now ships an explicit all-rights-reserved `LICENSE`, so every app starts strict and the owner opts in to sharing. Switching to a permissive licence (MIT or Apache-2.0) is a one-file swap, described in the README. Rejected: a commented-out alternative inside `LICENSE` (GitHub and licence scanners read the whole file, so it would be misdetected) and starting with MIT (opening up later is easy, taking it back for code already shared is not).

## 2026-10-14: Shared design rules have their master copy in the template

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

`DESIGN.md` was kept identical in the three sibling apps by hand, with no single place to start a change, and the copies had drifted (Snoozer was missing the Loading section; the Tracker for Simkl icon row was out of date in two apps). The android-app template (`wimvdon/android-app`) now holds the master copy; each app keeps a full copy so Claude sessions can read the rules without opening another repository, and only its "This app" section is its own. Rejected: keeping the file only in the template (sessions in an app would have to fetch it every time) and a shared library for the design kit (a new dependency and more setup than three small apps need). The design kit files (`ui/theme/`) stay in the apps.

## 2026-10-13: Template baseline

- **Language/UI:** Kotlin + Jetpack Compose + Material 3, single `app` module. This is Google's
  recommended, mainstream stack with the most documentation and examples.
- **Tool versions (latest stable on this date):** Gradle 9.8.1, Android Gradle Plugin 9.4.1
  (uses its built-in Kotlin support, so no separate `kotlin-android` plugin), Kotlin 2.4.21
  (Compose compiler plugin), Compose BOM 2026.09.00. Dependabot keeps these current.
- **minSdk 31 (Android 12).** The owner installs apps on their own, recent phone, so older
  Android versions aren't worth the extra code and testing. Android 12 brings Material You dynamic
  colour (no fallback code path), the modern splash screen and per-app language settings. It still
  covers the large majority of active devices. Lower it only if someone with an older phone needs
  the app.
- **compileSdk / targetSdk 37 (Android 17)**, the latest stable API level. The minor SDK release
  37.2 exists but isn't needed by anything yet.
- **Java 17 bytecode, JDK 21 to build.** JDK 21 is what Claude Code cloud sessions provide, so local
  checks match CI exactly.
- **Version numbers:** release `X.Y.Z` → `versionCode = X*10000 + Y*100 + Z`, passed in by the release
  workflow. All other builds use `git describe --tags --long` (e.g. `1.2.0-3-gabc1234`), falling back to
  `0.0.0-dev`, so a dev build can never be mistaken for a release. Version logic lives in
  `scripts/release_version.py` (unit tested) and `app/build.gradle.kts`.
- **Debug builds use `applicationIdSuffix = ".debug"`** so a pull request's APK installs next to the
  released app instead of conflicting with it.
- **Releases are GitHub Releases with a signed APK**, published by `gh release create` (preinstalled
  on runners) instead of a third-party action, which means one fewer dependency with write access.
  The R8 mapping file is attached to each release.
- **Signing secrets** are base64 and decoded by a tolerant, tested script (`scripts/decode_keystore.py`)
  that never prints the secret. The key password is checked with a small Java program
  (`scripts/VerifySigningKey.java`), because `keytool` ignores the key password of PKCS12 keystores and
  the build would otherwise fail later with an unclear error.
- **Caching:** `gradle/actions/setup-gradle` with `cache-provider: basic` (MIT licensed). The default
  "enhanced" provider is closed source under separate terms of use.
- **CI artifacts:** the debug APK is uploaded unzipped (`archive: false`) so it can be installed on a
  phone straight from the download.
- **Languages:** English (default), Dutch, French, German, Spanish and Italian, the languages every app built from this template ships. `generateLocaleConfig`
  makes the app appear under Android's per-app language settings.
- **Persistence:** DataStore when needed (version in the catalog, not added as a dependency yet). No
  network, analytics or crash-reporting libraries.
- **No instrumented/UI tests** yet: they need an emulator in CI (slow, flaky). Logic is kept in plain
  Kotlin and unit tested instead. Manual device checks are listed in `docs/testing.md`.
- **No lint baseline:** the template has zero lint issues.
- **Play Store upload** is prepared but commented out in `release.yml` until a Play Console app and
  service account exist.
