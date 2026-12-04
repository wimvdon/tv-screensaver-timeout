# Testing

## Automatic (CI, on every pull request and push to `main`)

| Check | Command | Catches |
|---|---|---|
| Release script tests | `python3 -m unittest discover -s scripts/tests` | Version maths, keystore-secret decoding |
| Unit tests | `./gradlew testDebugUnitTest` | Logic bugs in plain-Kotlin classes (`app/src/test/`) |
| Lint | `./gradlew lintDebug` | Android API misuse, missing translations, accessibility, hard-coded text, … (errors fail the build) |
| Debug build | `./gradlew assembleDebug` | Compile errors; produces the APK to test on the phone |
| Release build | `./gradlew assembleRelease` | Problems caused by R8 minification / resource shrinking |
| Emulator tests (by hand only) | `scripts/emulator-flows.sh` (own workflow, see below) | The real app on an Android TV emulator, driven with the remote's keys: the setup screen, the permission, choosing a time, Keep this setting, Restore, Dutch, largest text, no crash |

Reports (test results, lint HTML) are attached to every CI run as the `reports` artifact, also
when the run fails.

Run all of it locally before pushing:
```sh
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
python3 -m unittest discover -s scripts/tests
```

### Writing unit tests
- Every logic change gets a test. Put logic in plain Kotlin classes (no Android types) and test
  them with JUnit in `app/src/test/kotlin/`, mirroring the package. See `TapCounterTest`.
- Test names describe behaviour in words: `` fun `tap stops at the maximum`() ``.
- No instrumented/UI tests (AndroidX Test, Compose UI tests). What needs a device goes in the
  emulator tests below.

## Emulator tests

Unit tests run on the JVM; some things only show on the TV (which item has the focus, what the
remote's keys do, what Android's screen-off timeout really is). For those,
`.github/workflows/emulator.yml` ("Emulator tests") starts an Android 14 **TV** emulator (1080p).
It runs **only when started**: Actions → Emulator tests → Run workflow on a branch, or a Claude
Code session starts it when a change needs a device (see `CLAUDE.md`). A run takes 10 to 15
minutes. It builds and installs the debug APK and runs `scripts/emulator-flows.sh`, which presses
the remote's D-pad keys with `adb` and checks what is on screen and which item has the focus with
`uiautomator` (`scripts/emulator_ui.py`, tested in `scripts/tests/`). It checks:

- **Setup:** a fresh install shows "Permission needed" with the command for this build's package
  name, and Check again keeps showing it while the permission is missing;
- **Permission given** (the script runs the `appops` command the screen shows): Check again shows
  the choices, and the default of 1 minute is written to the TV;
- **Choosing a time** with the remote (30 seconds, 90 seconds, 1 minute): the time in the header card
  changes and Android's real `screen_off_timeout` has that value;
- **Keep this setting:** left from the choices reaches the switch and right goes back to the first
  choice; on, a value the TV changed is put back when the app opens; off, it is left
  alone;
- **Restore the TV's setting:** the value from before the first change comes back (the item
  disappears afterwards);
- Dutch (also the setup screen without the permission) and the largest font size (the remote still
  reaches the choices);
- no crash or freeze in the log, and the app still runs at the end.

Every step keeps a screenshot (and what uiautomator saw), and the permission-to-restore flows a
video. Results: the job summary, the `emulator-results` artifact, and the branch
`emulator-results/<branch>` (README.md with every check, `shots/`, `video/`, `logcat.txt`), which
can be read on GitHub without downloading anything. These branches are overwritten on every run;
delete old ones whenever you like.

A TV app has no taps: `focus_on LABEL` presses a D-pad key until the item with that text has the
focus, `check_open` then presses OK on it, `check_text` looks at what appeared and `check_setting`
reads Android's value.

**Not covered:** "Open settings" on the setup screen (it opens a screen of the emulator's own
Settings app, which differs per TV image); what happens after a restart of the TV (the boot
receiver and the jobs that put the value back later, which need a reboot and minutes of waiting);
the Google TV screensaver and the Philips one themselves; the real remote. Those stay in the manual
checklist.

To run them yourself, start an Android TV emulator (Android Studio → Device Manager → TV, API 34),
then from the repository root:

```sh
./gradlew assembleDebug
bash scripts/emulator-flows.sh
```

The emulator on GitHub's runners is slow and sometimes stalls. When a check fails, look at its
screenshot first: a screen that was still loading is a timing problem in the script (give
`check_text` more seconds), not a bug in the app.

## Manual (on the TV)

What automation can't check: how it looks and works on a real TV. For each pull request (before or
after it is merged: merging only waits for green CI), install the debug APK (see README, "Testing a
pull request") and follow the steps in the pull request description. In addition, check every now
and then (always before a release). The emulator tests' screenshots already show the screens,
Dutch and the largest text on an emulator; these checks are about a real TV:

- [ ] The app opens from the TV's app list (its banner shows), and every item can be reached and
      chosen with the remote; the focused item is clearly highlighted.
- [ ] **Without the permission** (fresh install): the setup screen shows the ADB command with this
      build's package name. After running it, **Check again** shows the settings.
- [ ] **Choosing a time** updates "starts after" at the top. Leave the remote alone: the Google TV
      screensaver starts after that time, not the Philips one.
- [ ] **Restart** the TV (unplug it, or Settings › System › Restart). After about two minutes,
      open the app: the chosen time is still set.
- [ ] **Restore the TV's setting** puts back the original time and turns off Keep this setting.
- [ ] **Language**: Settings › System › Language, or the app's own language in Settings › Apps.
      All text is translated.
- [ ] **Back** leaves the app.
- [ ] After a release: install the release APK over the previous release (`adb install -r`). It
      updates and keeps the permission and settings.

## Reading a crash from a release build
Release builds are minified, so stack traces show short names like `a.b.c`. Download
`<app>-<version>-mapping.txt` from the matching GitHub Release and decode the trace with R8's
`retrace` (Android SDK `cmdline-tools/latest/bin/retrace`):
```sh
retrace <app>-<version>-mapping.txt stacktrace.txt
```
Or ask Claude Code to do it: give it the stack trace and the version.
