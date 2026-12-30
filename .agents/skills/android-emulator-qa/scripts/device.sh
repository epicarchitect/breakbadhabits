#!/usr/bin/env bash
# Android emulator/device QA helper for Break Bad Habits.
# Usage: device.sh <command> [args...]   (see help)
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$SCRIPT_DIR/../../../.." && pwd)"

ANDROID_SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
ADB="${ADB:-$ANDROID_SDK/platform-tools/adb}"
EMULATOR="${EMULATOR:-$ANDROID_SDK/emulator/emulator}"
MAESTRO="${MAESTRO:-$HOME/.maestro/bin/maestro}"
PKG="${PKG:-kolmachikhin.alexander.breakbadhabits}"
ACTIVITY="${ACTIVITY:-epicarchitect.breakbadhabits.MainActivity}"
AUDIT_OUT="${AUDIT_OUT:-$ROOT/build/android-emulator-qa/current}"
DEFAULT_AVD="${DEFAULT_AVD:-Pixel_7_Concept}"
WAIT_BOOT_SECONDS="${WAIT_BOOT_SECONDS:-240}"

die() { echo "device.sh: $*" >&2; exit 1; }
usage() {
    cat <<EOF
Usage: device.sh <command> [args]

Commands:
  doctor                     Check SDK, adb, emulator, AVDs, Maestro, APK
  boot [AVD]                 Boot headless emulator (default $DEFAULT_AVD) or reuse connected emulator
  stop                       Kill connected emulator(s)
  install [flavor|apk]       Install newest debug APK for flavor (default googleplay) or given APK
  reset                      Force-stop and clear app data
  launch                     Start MainActivity with am start -W (prints launch timing)
  screenshot <name> [id]     Save $AUDIT_OUT/screens/<name>.png (optional physical display id)
  ui <name>                  Dump UI hierarchy + run touch-target/label audit
  font <scale>               Set system font_scale (e.g. 1.0/1.3/1.5)
  locale <lang|reset>        Set app locale (en/ru) or reset to system
  rotate <portrait|landscape|reset>
  nav <gesture|threebutton>  Switch navigation bar mode
  ime                        Print current IME visibility
  logs-clear                 Clear all logcat buffers before a fresh scenario group
  logs [name]                Save app logcat, crash buffer, LeakCanary, ANR, meminfo
  mem [name]                 Save dumpsys meminfo and print TOTAL PSS/RSS
  startup [name]             Cold start measurement (am force-stop + am start -W)
  gfx-reset                  Reset gfxinfo stats
  gfx <name>                 Save dumpsys gfxinfo and print frame stats
  network <offline|online>   Toggle airplane mode for offline/degraded-network checks
  resize <WxH|reset>         Override display size for narrow/window-resize checks
  status                     Print device/app state summary

Env: AUDIT_OUT (default: $ROOT/build/android-emulator-qa/current)
     ANDROID_SERIAL (optional emulator serial; non-emulator devices are rejected)
EOF
}

require_adb() {
    [ -x "$ADB" ] || die "adb not found at $ADB (set ANDROID_HOME or ADB)"
}

device_serial() {
    local serial
    if [ -n "${ANDROID_SERIAL:-}" ]; then
        case "$ANDROID_SERIAL" in
            emulator-*) ;;
            *) die "refusing non-emulator ANDROID_SERIAL='$ANDROID_SERIAL'; this helper only targets emulator-* devices" ;;
        esac
        printf '%s\n' "$ANDROID_SERIAL"
        return 0
    fi
    [ -x "$ADB" ] || return 1
    serial="$("$ADB" devices | awk 'NR > 1 && $2 == "device" {print $1}' | awk '/^emulator-/{print; exit}')"
    [ -n "$serial" ] || return 1
    printf '%s\n' "$serial"
}

require_device() {
    local serial
    serial="$(device_serial)" || die "no connected emulator; run: $0 boot [AVD]"
    printf '%s\n' "$serial"
}

d_adb() {
    local serial
    serial="$(require_device)"
    "$ADB" -s "$serial" "$@"
}

ensure_dirs() {
    mkdir -p "$AUDIT_OUT"/{screens,ui,logs,reports,flows}
}

sanitize_name() {
    printf '%s' "$1" | sed 's/[^A-Za-z0-9._-]/_/g'
}

cmd_doctor() {
    echo "ROOT=$ROOT"
    echo "ANDROID_SDK=$ANDROID_SDK"
    echo "AUDIT_OUT=$AUDIT_OUT"
    if [ -x "$ADB" ]; then
        echo "adb: $("$ADB" version | head -1)"
        echo "connected devices:"
        "$ADB" devices | awk 'NR > 1 {print "  " $0}'
    else
        echo "adb: MISSING ($ADB)"
    fi
    if [ -x "$EMULATOR" ]; then
        echo "emulator: $EMULATOR"
        echo "AVDs (project minSdk=31; verify API 31 coverage separately if none below matches):"
        local avd cfg api
        while IFS= read -r avd; do
            [ -n "$avd" ] || continue
            cfg="$HOME/.android/avd/$avd.avd/config.ini"
            api="?"
            if [ -f "$cfg" ]; then
                api="$(sed -n 's/^image\.sysdir\.1=.*android-\([0-9][0-9.]*\)\/.*/\1/p' "$cfg" | head -1)"
            fi
            echo "  $avd (API ${api:-?})"
        done < <("$EMULATOR" -list-avds)
    else
        echo "emulator: MISSING ($EMULATOR)"
    fi
    if [ -x "$MAESTRO" ] || command -v maestro >/dev/null 2>&1; then
        local maestro_bin="$MAESTRO"
        [ -x "$maestro_bin" ] || maestro_bin="$(command -v maestro)"
        echo "maestro: $maestro_bin ($("$maestro_bin" --version 2>/dev/null | tail -1))"
    else
        echo "maestro: MISSING"
    fi
    local apk
    apk="$(ls -t "$ROOT"/android-app/build/outputs/apk/googleplay/debug/*.apk 2>/dev/null | head -1 || true)"
    echo "googleplay debug APK: ${apk:-MISSING (run ./gradlew :android-app:assembleGoogleplayDebug)}"
    command -v python3 >/dev/null 2>&1 && echo "python3: $(python3 --version)" || echo "python3: MISSING"
}

device_ready() {
    local serial="$1" boot pm user focus dump
    READY_STAGE="sys.boot_completed"
    boot="$("$ADB" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
    [ "$boot" = "1" ] || return 1
    READY_STAGE="package manager"
    pm="$("$ADB" -s "$serial" shell pm path android 2>/dev/null | tr -d '\r' || true)"
    grep -q '^package:' <<<"$pm" || return 1
    READY_STAGE="activity manager"
    user="$("$ADB" -s "$serial" shell am get-current-user 2>/dev/null | tr -d '\r' || true)"
    grep -Eq '^[0-9]+$' <<<"$user" || return 1
    READY_STAGE="window focus"
    focus="$("$ADB" -s "$serial" shell dumpsys window 2>/dev/null | tr -d '\r' || true)"
    grep -Eq 'mCurrentFocus=Window\{' <<<"$focus" || return 1
    READY_STAGE="uiautomator"
    dump="$("$ADB" -s "$serial" shell uiautomator dump /sdcard/release_audit_ready.xml 2>&1 | tr -d '\r' || true)"
    grep -Eqi 'dumped' <<<"$dump" || return 1
    "$ADB" -s "$serial" shell rm -f /sdcard/release_audit_ready.xml >/dev/null 2>&1 || true
    READY_STAGE="ready"
}

set_emulator_animations() {
    local serial="$1"
    case "$serial" in
        emulator-*) ;;
        *) die "refusing to change animation scales on non-emulator device '$serial'" ;;
    esac
    local scale
    for scale in window_animation_scale transition_animation_scale animator_duration_scale; do
        "$ADB" -s "$serial" shell settings put global "$scale" 1 >/dev/null
    done
}

cmd_boot() {
    require_adb
    local avd="${1:-$DEFAULT_AVD}"
    local serial="" connected_serial="" ready="" waited=0
    local preexisting_serials="" candidate="" listed=""
    READY_STAGE=""
    if [ -n "${ANDROID_SERIAL:-}" ]; then
        case "$ANDROID_SERIAL" in
            emulator-*) ;;
            *) die "refusing non-emulator ANDROID_SERIAL='$ANDROID_SERIAL'; boot only targets emulator-* devices" ;;
        esac
    fi
    serial="$(device_serial 2>/dev/null || true)"
    if [ -n "$serial" ]; then
        connected_serial="$serial"
        echo "waiting for connected emulator $serial..."
        while [ "$waited" -lt "$WAIT_BOOT_SECONDS" ]; do
            if ! "$ADB" devices | awk 'NR > 1 && $2 == "device" {print $1}' | grep -Fxq "$serial"; then
                READY_STAGE="adb device disconnected"
                serial=""
                break
            fi
            if device_ready "$serial"; then
                ready=1
                break
            fi
            sleep 2
            waited=$((waited + 2))
        done
        if [ "$ready" = "1" ]; then
            set_emulator_animations "$serial"
            "$ADB" -s "$serial" shell wm dismiss-keyguard >/dev/null 2>&1 || true
            echo "using connected emulator: $serial (animations enabled)"
            return 0
        fi
        die "connected emulator $connected_serial did not become ready in ${WAIT_BOOT_SECONDS}s (last check: ${READY_STAGE:-unknown})"
    fi
    [ -x "$EMULATOR" ] || die "emulator not found at $EMULATOR"
    "$EMULATOR" -list-avds | grep -Fxq "$avd" || die "unknown AVD '$avd'; available: $("$EMULATOR" -list-avds | tr '\n' ' ')"
    ensure_dirs
    local log="$AUDIT_OUT/logs/emulator.log"
    preexisting_serials="$("$ADB" devices | awk 'NR > 1 && $1 != "" {print $1}' || true)"
    echo "booting AVD $avd (headless), log: $log"
    nohup "$EMULATOR" -avd "$avd" -no-window -no-audio -no-boot-anim -no-snapshot \
        -gpu swiftshader_indirect >"$log" 2>&1 &
    waited=0
    serial=""
    ready=""
    READY_STAGE="adb device"
    while [ "$waited" -lt "$WAIT_BOOT_SECONDS" ]; do
        listed="$("$ADB" devices | awk 'NR > 1 && $2 == "device" {print $1}' || true)"
        serial=""
        for candidate in $listed; do
            case "$candidate" in
                emulator-*)
                    if ! grep -Fxq "$candidate" <<<"$preexisting_serials"; then
                        serial="$candidate"
                        break
                    fi
                    ;;
            esac
        done
        if [ -n "$serial" ]; then
            if device_ready "$serial"; then
                ready=1
                break
            fi
        else
            READY_STAGE="adb device"
        fi
        sleep 2
        waited=$((waited + 2))
    done
    if [ "$ready" != "1" ]; then
        tail -20 "$log" >&2 || true
        die "emulator did not become ready in ${WAIT_BOOT_SECONDS}s (last check: ${READY_STAGE:-adb device})"
    fi
    set_emulator_animations "$serial"
    "$ADB" -s "$serial" shell wm dismiss-keyguard >/dev/null 2>&1 || true
    echo "booted $serial in ~${waited}s (animations enabled)"
}

cmd_stop() {
    require_adb
    local serials serial waited
    serials="$("$ADB" devices | awk 'NR > 1 && $2 == "device" {print $1}')"
    [ -n "$serials" ] || { echo "no connected devices"; return 0; }
    for serial in $serials; do
        case "$serial" in
            emulator-*)
                "$ADB" -s "$serial" emu kill >/dev/null 2>&1 || true
                waited=0
                while [ "$waited" -lt 30 ]; do
                    if ! "$ADB" devices | awk 'NR > 1 {print $1}' | grep -Fxq "$serial"; then
                        break
                    fi
                    sleep 1
                    waited=$((waited + 1))
                done
                if "$ADB" devices | awk 'NR > 1 {print $1}' | grep -Fxq "$serial"; then
                    echo "warning: $serial still listed by adb after kill" >&2
                else
                    echo "stopped $serial"
                fi
                ;;
            *)
                echo "skipped non-emulator device $serial"
                ;;
        esac
    done
}

cmd_install() {
    require_adb
    local arg="${1:-googleplay}"
    local apk=""
    if [ -f "$arg" ]; then
        apk="$arg"
    elif [ "$arg" = "googleplay" ] || [ "$arg" = "rustore" ]; then
        apk="$(ls -t "$ROOT"/android-app/build/outputs/apk/"$arg"/debug/*.apk 2>/dev/null | head -1 || true)"
        local flavor_task="Googleplay"
        [ "$arg" = "rustore" ] && flavor_task="Rustore"
        [ -n "$apk" ] || die "no debug APK for $arg; run ./gradlew :android-app:assemble${flavor_task}Debug"
    else
        die "usage: $0 install [googleplay|rustore|/path/to.apk]"
    fi
    echo "installing $apk"
    d_adb install -r -g "$apk" | tail -3
}

cmd_reset() {
    d_adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
    d_adb shell pm clear "$PKG" | tail -1
}

cmd_launch() {
    ensure_dirs
    local out
    out="$(d_adb shell am start -W -n "$PKG/$ACTIVITY" 2>&1)"
    printf '%s\n' "$out" | tee "$AUDIT_OUT/logs/launch.txt"
}

screencap_supports_display() {
    local help
    help="$(d_adb shell screencap -h 2>&1 | tr -d '\r' || true)"
    grep -Eq -- '(^|[[:space:]])-d([[:space:]:]|$)|\[-d[[:space:]]' <<<"$help"
}

active_display_id() {
    local ids id
    ids="$(d_adb shell dumpsys SurfaceFlinger --display-id 2>/dev/null | tr -d '\r' || true)"
    id="$(awk '/Display [0-9]+.*HWC display/ {print $2; exit}' <<<"$ids")"
    if [ -z "$id" ]; then
        id="$(awk '/Display [0-9]+/ {print $2; exit}' <<<"$ids")"
    fi
    case "$id" in
        ''|*[!0-9]*) id="" ;;
    esac
    printf '%s' "$id"
}

cmd_screenshot() {
    local raw="${1:-}"
    [ -n "$raw" ] || die "usage: $0 screenshot <name> [display-id]"
    local display_id="${2:-}"
    if [ -n "$display_id" ]; then
        printf '%s' "$display_id" | grep -Eq '^[0-9]+$' || die "invalid display id: $display_id"
        screencap_supports_display || die "screencap does not support -d on this device"
    elif screencap_supports_display; then
        display_id="$(active_display_id)"
        [ -n "$display_id" ] || die "could not resolve physical display id; pass it explicitly: $0 screenshot $raw <display-id>"
    fi
    local name
    name="$(sanitize_name "$raw")"
    ensure_dirs
    local path="$AUDIT_OUT/screens/$name.png"
    local tmp="$path.tmp.$$"
    local where="default display"
    if [ -n "$display_id" ]; then
        where="display $display_id"
    fi
    local err=""
    if [ -n "$display_id" ]; then
        if ! err="$(d_adb exec-out screencap -p -d "$display_id" 2>&1 >"$tmp")"; then
            rm -f "$tmp"
            die "screencap failed on $where: ${err:-unknown error}"
        fi
    else
        if ! err="$(d_adb exec-out screencap -p 2>&1 >"$tmp")"; then
            rm -f "$tmp"
            die "screencap failed on $where: ${err:-unknown error}"
        fi
    fi
    local sig
    sig="$(od -An -tx1 -N8 "$tmp" 2>/dev/null | tr -d ' \n' || true)"
    if [ "$sig" != "89504e470d0a1a0a" ]; then
        local head
        head="$(head -c 200 "$tmp" 2>/dev/null | tr -cd '[:print:]\n' || true)"
        rm -f "$tmp"
        die "screenshot is not a valid PNG on $where: ${err:-${head:-empty output}}"
    fi
    local bytes
    bytes="$(wc -c <"$tmp" | tr -d ' ')"
    if [ "$bytes" -le 1000 ]; then
        rm -f "$tmp"
        die "screenshot is suspiciously small ($bytes bytes) on $where"
    fi
    mv -f "$tmp" "$path"
    echo "screenshot: $path (${bytes} bytes, $where)"
    if [ "$bytes" -lt 10000 ]; then
        echo "warning: small PNG, screen may be black/locked; inspect it with ReadMediaFile" >&2
    fi
}

density() {
    d_adb shell wm density | awk '/density/ {for (i=1; i<=NF; i++) if ($i ~ /^[0-9]+$/) {print $i; exit}}'
}

cmd_ui() {
    local raw="${1:-}"
    [ -n "$raw" ] || die "usage: $0 ui <name>"
    local name
    name="$(sanitize_name "$raw")"
    ensure_dirs
    local xml="$AUDIT_OUT/ui/$name.xml"
    local report="$AUDIT_OUT/reports/ui-$name.txt"
    local dump_out
    dump_out="$(d_adb shell uiautomator dump /sdcard/release_audit_ui.xml 2>&1 || true)"
    printf '%s\n' "$dump_out" | grep -qi "dumped" || {
        printf '%s\n' "$dump_out" >&2
        die "uiautomator dump failed (screen off/locked/animating?)"
    }
    d_adb exec-out cat /sdcard/release_audit_ui.xml >"$xml"
    grep -q "<hierarchy" "$xml" || die "invalid UI hierarchy xml: $xml"
    local dpi
    dpi="$(density)"
    [ -n "$dpi" ] || dpi=420
    python3 "$SCRIPT_DIR/ui_tree_audit.py" "$xml" --density "$dpi" --package "$PKG" | tee "$report"
    echo "ui xml: $xml"
    echo "ui report: $report"
}

cmd_font() {
    local scale="${1:-}"
    [ -n "$scale" ] || die "usage: $0 font <scale>"
    printf '%s' "$scale" | grep -Eq '^[0-9]+(\.[0-9]+)?$' || die "invalid font scale: $scale"
    d_adb shell settings put system font_scale "$scale"
    sleep 1
    echo "font_scale=$(d_adb shell settings get system font_scale | tr -d '\r')"
}

cmd_locale() {
    local lang="${1:-}"
    [ -n "$lang" ] || die "usage: $0 locale <en|ru|reset>"
    if [ "$lang" = "reset" ]; then
        d_adb shell cmd locale set-app-locales "$PKG"
    else
        printf '%s' "$lang" | grep -Eq '^[a-z]{2}(-[A-Za-z]{2})?$' || die "invalid locale: $lang"
        d_adb shell cmd locale set-app-locales "$PKG" --locales "$lang"
    fi
    sleep 1
    echo "app locales: $(d_adb shell cmd locale get-app-locales "$PKG" | tr -d '\r')"
}

cmd_rotate() {
    local mode="${1:-}"
    case "$mode" in
        portrait) d_adb shell wm user-rotation lock 0 ;;
        landscape) d_adb shell wm user-rotation lock 1 ;;
        reset) d_adb shell wm user-rotation free ;;
        *) die "usage: $0 rotate <portrait|landscape|reset>" ;;
    esac
    sleep 1
    echo "user-rotation: $(d_adb shell wm user-rotation | tr -d '\r' | head -1)"
}

cmd_nav() {
    local mode="${1:-}"
    local gesture="com.android.internal.systemui.navbar.gestural"
    local three="com.android.internal.systemui.navbar.threebutton"
    local enable="" disable=""
    case "$mode" in
        gesture) enable="$gesture"; disable="$three" ;;
        threebutton) enable="$three"; disable="$gesture" ;;
        *) die "usage: $0 nav <gesture|threebutton>" ;;
    esac
    d_adb shell cmd overlay enable "$enable" >/dev/null 2>&1 || d_adb shell cmd overlay enable --user 0 "$enable" >/dev/null
    d_adb shell cmd overlay disable "$disable" >/dev/null 2>&1 || d_adb shell cmd overlay disable --user 0 "$disable" >/dev/null
    sleep 1
    d_adb shell cmd overlay list | grep -E "navbar\.(gestural|threebutton)"
}

cmd_ime() {
    d_adb shell dumpsys input_method | grep -E "mInputShown|mShowRequested" | head -5 || true
}

cmd_logs_clear() {
    d_adb logcat -b all -c
    echo "logcat cleared (all buffers)"
}

cmd_network() {
    local mode="${1:-}"
    case "$mode" in
        offline) d_adb shell cmd connectivity airplane-mode enable ;;
        online) d_adb shell cmd connectivity airplane-mode disable ;;
        *) die "usage: $0 network <offline|online>" ;;
    esac
    sleep 1
    echo "airplane-mode: $(d_adb shell cmd connectivity airplane-mode | tr -d '\r')"
}

cmd_resize() {
    local size="${1:-}"
    if [ "$size" = "reset" ]; then
        d_adb shell wm size reset
    else
        printf '%s' "$size" | grep -Eq '^[0-9]+x[0-9]+$' || die "usage: $0 resize <WxH|reset>"
        d_adb shell wm size "$size"
    fi
    sleep 1
    d_adb shell wm size
}

cmd_logs() {
    local raw="${1:-snapshot}"
    local name
    name="$(sanitize_name "$raw")"
    ensure_dirs
    local pid
    pid="$(d_adb shell pidof -s "$PKG" 2>/dev/null | tr -d '\r' || true)"
    local applog="$AUDIT_OUT/logs/$name-logcat-app.txt"
    if [ -n "$pid" ]; then
        d_adb logcat -d --pid="$pid" -v time >"$applog"
    else
        applog="$AUDIT_OUT/logs/$name-logcat-all.txt"
        d_adb logcat -d -v time >"$applog"
    fi
    local crash="$AUDIT_OUT/logs/$name-crash.txt"
    d_adb logcat -b crash -d -v time >"$crash"
    local leak="$AUDIT_OUT/logs/$name-leakcanary.txt"
    d_adb logcat -d -v time | grep -i "leakcanary" >"$leak" || true
    local anr="$AUDIT_OUT/logs/$name-lastanr.txt"
    d_adb shell dumpsys activity lastanr >"$anr"
    local meminfo="$AUDIT_OUT/logs/$name-meminfo.txt"
    d_adb shell dumpsys meminfo "$PKG" >"$meminfo"
    local crash_hits fatal_hits leak_hits
    crash_hits="$(wc -c <"$crash" | tr -d ' ')"
    fatal_hits="$(grep -c -E "FATAL EXCEPTION|AndroidRuntime|ANR in|am_anr" "$applog" || true)"
    leak_hits="$(grep -c -iE "leaked|leak trace|leaks?: [0-9]" "$leak" || true)"
    echo "logs saved: $name"
    echo "  app log:    $applog (fatal/ANR lines: ${fatal_hits:-0})"
    echo "  crash buf:  $crash (${crash_hits} bytes)"
    echo "  leakcanary: $leak (leak-like lines: ${leak_hits:-0})"
    echo "  lastanr:    $anr"
    echo "  meminfo:    $meminfo"
}

cmd_mem() {
    local raw="${1:-snapshot}"
    local name
    name="$(sanitize_name "$raw")"
    ensure_dirs
    local file="$AUDIT_OUT/logs/$name-meminfo.txt"
    d_adb shell dumpsys meminfo "$PKG" >"$file"
    local pss rss
    pss="$(awk '/TOTAL PSS:/ {print $3; exit}' "$file" || true)"
    rss="$(awk '/TOTAL RSS:/ {print $3; exit}' "$file" || true)"
    [ -n "$pss" ] || pss="$(awk '/^ *TOTAL / {print $2; exit}' "$file" || true)"
    printf '%s\t%s\t%s\t%s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$name" "$pss" "$rss" >>"$AUDIT_OUT/reports/mem-history.tsv"
    echo "mem $name: TOTAL PSS=${pss:-?} KB, TOTAL RSS=${rss:-?} KB"
    echo "raw: $file"
    echo "history: $AUDIT_OUT/reports/mem-history.tsv"
}

cmd_startup() {
    local raw="${1:-launch}"
    local name
    name="$(sanitize_name "$raw")"
    ensure_dirs
    local file="$AUDIT_OUT/logs/$name-startup.txt"
    d_adb shell am force-stop "$PKG" >/dev/null
    sleep 1
    d_adb shell am start -W -n "$PKG/$ACTIVITY" >"$file" 2>&1
    grep -E "Status:|LaunchState:|TotalTime:|WaitTime:|Activity:" "$file" || cat "$file"
    echo "startup output: $file"
}

cmd_gfx_reset() {
    d_adb shell dumpsys gfxinfo "$PKG" reset | tail -2
}

cmd_gfx() {
    local raw="${1:-snapshot}"
    local name
    name="$(sanitize_name "$raw")"
    ensure_dirs
    local file="$AUDIT_OUT/logs/$name-gfxinfo.txt"
    d_adb shell dumpsys gfxinfo "$PKG" >"$file"
    grep -E "Total frames rendered|Janky frames|percentile" "$file" | head -12 || true
    echo "gfxinfo: $file"
}

cmd_status() {
    local serial
    serial="$(require_device)"
    echo "serial: $serial"
    echo "foreground: $(d_adb shell dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity' | head -1 | tr -d '\r')"
    echo "font_scale: $(d_adb shell settings get system font_scale | tr -d '\r')"
    echo "animations: window=$(d_adb shell settings get global window_animation_scale | tr -d '\r') transition=$(d_adb shell settings get global transition_animation_scale | tr -d '\r') animator=$(d_adb shell settings get global animator_duration_scale | tr -d '\r')"
    echo "app locales: $(d_adb shell cmd locale get-app-locales "$PKG" | tr -d '\r')"
    echo "network: airplane-mode=$(d_adb shell cmd connectivity airplane-mode | tr -d '\r')"
    echo "rotation: $(d_adb shell wm user-rotation | tr -d '\r' | head -1)"
    echo "ime: $(d_adb shell dumpsys input_method | grep -E 'mInputShown' | head -1 | tr -d '\r')"
    echo "display: $(d_adb shell wm size | tr -d '\r' | tail -1) / $(d_adb shell wm density | tr -d '\r' | head -1)"
}

case "${1:-help}" in
    doctor) cmd_doctor ;;
    boot) shift; cmd_boot "$@" ;;
    stop) cmd_stop ;;
    install) shift; cmd_install "$@" ;;
    reset) cmd_reset ;;
    launch) cmd_launch ;;
    screenshot) shift; cmd_screenshot "$@" ;;
    ui) shift; cmd_ui "$@" ;;
    font) shift; cmd_font "$@" ;;
    locale) shift; cmd_locale "$@" ;;
    rotate) shift; cmd_rotate "$@" ;;
    nav) shift; cmd_nav "$@" ;;
    ime) cmd_ime ;;
    logs-clear) cmd_logs_clear ;;
    logs) shift; cmd_logs "$@" ;;
    mem) shift; cmd_mem "$@" ;;
    startup) shift; cmd_startup "$@" ;;
    gfx-reset) cmd_gfx_reset ;;
    gfx) shift; cmd_gfx "$@" ;;
    network) shift; cmd_network "$@" ;;
    resize) shift; cmd_resize "$@" ;;
    status) cmd_status ;;
    help|-h|--help) usage ;;
    *) usage >&2; die "unknown command: $1" ;;
esac
