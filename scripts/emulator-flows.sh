#!/bin/bash
# The emulator tests (docs/testing.md, "Emulator tests"): installs the debug APK on a running
# emulator and walks through the app the way a person does, keeping a screenshot of every step and
# a video. Run from the repository root with one emulator attached:
#
#   bash scripts/emulator-flows.sh [path/to/app-debug.apk] [out-dir]
#
# Results land in out-dir (default emulator-out): results.tsv, README.md, shots/*.png and *.xml
# (the screen as uiautomator sees it), video/*.mp4 and logcat.txt. Exits 1 when a check failed or
# the app crashed.
#
# Screensaver Timeout is an Android TV app, so it is driven the way a remote does it: D-pad keys and a
# check of which item has the focus. The helpers at the top work for every app. The part under
# "App flows" is this app's own: add a flow for every fix a person can see.

set -u
APK=${1:-$(ls app/build/outputs/apk/debug/*.apk | head -1)}
OUT=${2:-emulator-out}
# The debug build's package: appId in app/build.gradle.kts plus ".debug".
PKG="$(sed -n 's/^val appId = "\(.*\)"$/\1/p' app/build.gradle.kts).debug"
UI="python3 scripts/emulator_ui.py"

mkdir -p "$OUT/shots" "$OUT/video"
: > "$OUT/results.tsv"
FLOW=start

log() { echo "[$(date +%H:%M:%S)] $*"; }

# result STATUS STEP DETAIL [SCREENSHOT]
result() {
  printf '%s\t%s\t%s\t%s\t%s\n' "$1" "$FLOW" "$2" "$3" "${4:-}" >> "$OUT/results.tsv"
  log "$1 [$FLOW] $2: $3"
}

dump() {
  adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
  adb pull /sdcard/ui.xml "$OUT/ui.xml" > /dev/null 2>&1
}

# shot NAME: the screen and what uiautomator sees, as shots/NAME.png and shots/NAME.xml.
shot() {
  adb exec-out screencap -p > "$OUT/shots/$1.png"
  dump
  cp "$OUT/ui.xml" "$OUT/shots/$1.xml"
}

# tap LABEL [--contains]: taps the item with this text or description; false when it isn't there.
tap() {
  dump
  local at
  at=$($UI find "$OUT/ui.xml" "$@") || return 1
  adb shell input tap $at
  sleep 1.5
}

# check_tap STEP LABEL [--contains]
check_tap() {
  local step=$1; shift
  if tap "$@"; then
    shot "$FLOW-$step"
    result OK "$step" "tapped $1" "$FLOW-$step.png"
  else
    shot "$FLOW-$step-missing"
    result FAIL "$step" "not on screen: $1" "$FLOW-$step-missing.png"
  fi
}

# check_text STEP TEXT [SECONDS]: the text is on screen, within SECONDS (default 5); says how long it took.
check_text() {
  local start=$SECONDS limit=${3:-5}
  while :; do
    dump
    if $UI find "$OUT/ui.xml" "$2" --contains > /dev/null; then
      shot "$FLOW-$1"
      result OK "$1" "shows $2 after $((SECONDS - start)) s" "$FLOW-$1.png"
      return
    fi
    [ $((SECONDS - start)) -ge "$limit" ] && break
    sleep 0.5
  done
  shot "$FLOW-$1"
  result FAIL "$1" "doesn't show $2 within $limit s" "$FLOW-$1.png"
}

# pref FILE KEY: a string the app keeps in files/datastore/FILE (a Preferences DataStore).
pref() {
  adb exec-out run-as "$PKG" cat "files/datastore/$1" > "$OUT/prefs.pb" 2> /dev/null
  $UI pref "$OUT/prefs.pb" "$2"
}

back() { adb shell input keyevent KEYCODE_BACK; sleep 1.2; }

# start_app: (re)starts the app from scratch, as tapping its icon after it was closed.
start_app() {
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$ACT" > /dev/null
  sleep 3
}

# rotate 0|1: portrait (0) or landscape (1).
rotate() {
  adb shell settings put system accelerometer_rotation 0
  adb shell settings put system user_rotation "$1"
  sleep 3
}

rec_start() {
  adb shell screenrecord --bit-rate 6000000 --time-limit 170 "/sdcard/$1.mp4" &
  REC_PID=$!
  sleep 1
}

rec_stop() {
  adb shell pkill -INT screenrecord
  wait "$REC_PID" 2> /dev/null
  sleep 2
  adb pull "/sdcard/$1.mp4" "$OUT/video/" > /dev/null 2>&1
}

# ------------------------------------------------------------------ the remote (Android TV)
# key KEYCODE...: presses keys on the remote, one after the other.
key() {
  local k
  for k in "$@"; do
    adb shell input keyevent "$k"
    sleep 0.8
  done
}

# focus_on LABEL [KEY] [MAX]: presses KEY (default: down) until the item showing LABEL has the
# focus, at most MAX times; false when it never gets it. Nothing has the focus right after a
# screen opens: the first press selects the first item.
focus_on() {
  local label=$1 pressed=${2:-KEYCODE_DPAD_DOWN} max=${3:-12} i=0
  while :; do
    dump
    $UI focused "$OUT/ui.xml" "$label" --contains && return 0
    [ "$i" -ge "$max" ] && return 1
    key "$pressed"
    i=$((i + 1))
  done
}

# check_open STEP LABEL [KEY]: moves to the item showing LABEL and presses OK on it.
check_open() {
  local step=$1 label=$2 pressed=${3:-KEYCODE_DPAD_DOWN}
  if focus_on "$label" "$pressed"; then
    key KEYCODE_DPAD_CENTER
    sleep 1
    shot "$FLOW-$step"
    result OK "$step" "selected $label" "$FLOW-$step.png"
  else
    shot "$FLOW-$step-missing"
    result FAIL "$step" "$label never got the focus" "$FLOW-$step-missing.png"
  fi
}

# check_focus STEP LABEL [KEY]: moves to the item showing LABEL, without pressing OK on it.
check_focus() {
  local step=$1 label=$2 pressed=${3:-KEYCODE_DPAD_DOWN}
  if focus_on "$label" "$pressed" 3; then
    shot "$FLOW-$step"
    result OK "$step" "$label has the focus" "$FLOW-$step.png"
  else
    shot "$FLOW-$step-missing"
    result FAIL "$step" "$label never got the focus" "$FLOW-$step-missing.png"
  fi
}

# check_setting STEP KEY EXPECTED: Android's system setting KEY (read with `settings get system`) has this value.
check_setting() {
  local value
  value=$(adb shell settings get system "$2" | tr -d '\r')
  if [ "$value" = "$3" ]; then
    result OK "$1" "$2 is $value"
  else
    result FAIL "$1" "$2 is $value, expected $3"
  fi
}

# check_absent STEP TEXT: the text is not on screen (after a moment, so the screen has settled).
check_absent() {
  sleep 1.5
  dump
  if $UI find "$OUT/ui.xml" "$2" --contains > /dev/null; then
    shot "$FLOW-$1"
    result FAIL "$1" "still shows $2" "$FLOW-$1.png"
  else
    shot "$FLOW-$1"
    result OK "$1" "no longer shows $2" "$FLOW-$1.png"
  fi
}

log "Installing $APK ($PKG)"
adb shell settings put global hide_error_dialogs 1
adb shell settings put global anr_show_background 0
adb shell settings put system screen_off_timeout 1800000
adb shell svc power stayon true
# A fixed clock in the status bar, so screenshots only differ where the app does.
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter > /dev/null
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0930 > /dev/null
adb install -r -g "$APK" || { result FAIL install "adb install failed"; exit 1; }
ACT=$(adb shell cmd package resolve-activity --brief -c android.intent.category.LEANBACK_LAUNCHER "$PKG" | tail -1 | tr -d '\r')
adb logcat -c

# ================================================================== App flows
# This app's own checks. The app changes Android's screen-off timeout, which needs the "modify
# system settings" permission: a fresh install doesn't have it (the setup screen), and the flows
# give it with the same command the setup screen shows (appops), as a person does from a computer.
# The TV's real value is read back with `settings get system screen_off_timeout`.

# ------------------------------------------------------------------ first start: the permission is missing
FLOW=setup
start_app
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS > /dev/null
check_text opens "Permission needed" 30
check_text command "appops set $PKG WRITE_SETTINGS allow" 5
check_text buttons "Open settings" 5
# Check again, still without the permission: the setup screen stays.
check_open check-again "Check again"
check_text still-needed "Permission needed" 5

# ------------------------------------------------------------------ the permission is given
FLOW=grant
rec_start grant
adb shell appops set "$PKG" WRITE_SETTINGS allow
check_open check-again "Check again"
check_text settings-shown "Start screensaver after" 10
# "Keep this setting" is on from the start, so the default of 1 minute is written to the TV.
check_text default-one-minute "starts after 1 minute" 10
check_text philips-note "Philips screensaver starts after about 2 minutes" 5
check_setting tv-has-one-minute screen_off_timeout 60000

# ------------------------------------------------------------------ choosing a time, with the remote
FLOW=choices
check_open thirty "30 seconds"
check_text shows-thirty "starts after 30 seconds" 5
check_setting tv-has-thirty screen_off_timeout 30000
check_open ninety "90 seconds"
check_text shows-ninety "starts after 90 seconds" 5
check_setting tv-has-ninety screen_off_timeout 90000
check_open one-minute "1 minute" KEYCODE_DPAD_UP
check_text shows-one-minute "starts after 1 minute" 5
check_setting tv-has-one-minute screen_off_timeout 60000
check_open ninety-again "90 seconds"
check_text ninety-again-shown "starts after 90 seconds" 5

# ------------------------------------------------------------------ keep this setting
FLOW=keep
# On: when the TV changes the value, opening the app puts the chosen one back.
adb shell settings put system screen_off_timeout 120000
start_app
check_text put-back "starts after 90 seconds" 15
check_setting tv-has-ninety screen_off_timeout 90000
# The switch is the pill in the left column: left from the choices reaches it, right goes back
# to the first choice.
check_focus switch-reached "Keep this setting" KEYCODE_DPAD_LEFT
check_focus back-to-choices "30 seconds" KEYCODE_DPAD_RIGHT
# Off: the TV's own value is left alone.
check_open switch-off "Keep this setting" KEYCODE_DPAD_LEFT
adb shell settings put system screen_off_timeout 120000
start_app
check_text left-alone "starts after 2 minutes" 15
sleep 5
check_setting tv-keeps-two-minutes screen_off_timeout 120000
rec_stop grant

# ------------------------------------------------------------------ restore the TV's setting
# The value the TV had before the app first changed it (the script's 30 minutes) comes back.
FLOW=restore
check_text offers-restore "Back to 30 minutes" 5
check_open restore "Restore the TV"
check_text shows-original "starts after 30 minutes" 10
check_setting tv-has-original screen_off_timeout 1800000
check_absent restore-gone "Restore the TV"

# ------------------------------------------------------------------ Dutch
# The app's own language setting (Settings > System > Languages > App languages).
FLOW=dutch
adb shell cmd locale set-app-locales "$PKG" --locales nl-NL
start_app
check_text opens "Screensaver starten na" 20
check_text keep "Instelling vasthouden" 5
check_text current "start na 30 minuten" 5
# Without the permission: the Dutch setup screen.
adb shell appops set "$PKG" WRITE_SETTINGS default
start_app
check_text setup "Toestemming nodig" 20
check_text setup-button "Opnieuw controleren" 5
adb shell cmd locale set-app-locales "$PKG" --locales ""

# ------------------------------------------------------------------ largest text
# With the biggest font size the two columns become one scrolling column, and the remote still
# reaches the choices.
FLOW=large-text
adb shell settings put system font_scale 2.0
adb shell appops set "$PKG" WRITE_SETTINGS allow
start_app
check_text opens "Start screensaver after" 20
check_open one-minute "1 minute"
# The status line scrolls off the top with the biggest text, so read the TV's value instead.
check_setting chosen screen_off_timeout 60000
adb shell settings put system font_scale 1.0
adb shell settings put system screen_off_timeout 1800000

# ================================================================== End of the app flows

# ------------------------------------------------------------------ crashes
FLOW=health
adb logcat -d > "$OUT/logcat.txt"
if grep -E "FATAL EXCEPTION|ANR in $PKG" "$OUT/logcat.txt" > "$OUT/crashes.txt"; then
  result FAIL crashes "the app crashed or froze: see crashes.txt"
else
  result OK crashes "no crash or freeze in logcat"
fi
if adb shell pidof "$PKG" > /dev/null; then
  result OK running "the app still runs"
else
  result FAIL running "the app is gone"
fi

$UI report "$OUT/results.tsv" > "$OUT/README.md"
rm -f "$OUT/ui.xml" "$OUT/prefs.pb"
if grep -q "^FAIL" "$OUT/results.tsv"; then
  log "Some checks failed"
  exit 1
fi
log "All checks passed"
