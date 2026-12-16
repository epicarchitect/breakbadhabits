# Emulator runtime verification

Use for the runtime track of `release-audit`. All commands are for the local Android SDK/AVDs
verified on macOS (`ANDROID_HOME` default `$HOME/Library/Android/sdk`); `device.sh` resolves paths
itself. Read `SKILL.md` step 0 first and derive scenarios from the diff.

## Device helper

`.agents/skills/release-audit/scripts/device.sh` uses `AUDIT_OUT` (default
`build/release-audit/current`) and the app constants (`PKG=kolmachikhin.alexander.breakbadhabits`,
`ACTIVITY=epicarchitect.breakbadhabits.MainActivity`).

```bash
export AUDIT_OUT="$PWD/build/release-audit/<run-id>"
DEV=.agents/skills/release-audit/scripts/device.sh
"$DEV" doctor                       # SDK/adb/emulator/maestro/AVDs with API levels/APK paths
"$DEV" boot Pixel_7_Concept         # headless emulator; reuses a connected device
"$DEV" install googleplay           # newest debug APK (or pass an apk path)
"$DEV" reset                        # force-stop + pm clear app data
"$DEV" launch                       # am start -W, prints cold/warm launch time
"$DEV" screenshot home-empty        # $AUDIT_OUT/screens/home-empty.png
"$DEV" ui home-empty                # uiautomator XML + touch-target/label audit
"$DEV" font 1.5 | locale ru | rotate landscape | nav gesture | ime
"$DEV" network offline | online     # airplane mode for offline/degraded-network checks
"$DEV" resize 720x1280 | reset      # display-size override for narrow/window-resize checks
"$DEV" logs-clear                   # clear all logcat buffers before a scenario group
"$DEV" logs <name>                  # app logcat, crash buffer, LeakCanary, ANR, meminfo
"$DEV" mem before                   # dumpsys meminfo + TOTAL PSS/RSS summary
"$DEV" startup <name>               # cold start measurement
"$DEV" gfx-reset ; "$DEV" gfx <name># frame jank stats around a scroll/animation flow
"$DEV" status                       # current device/app state
"$DEV" stop                         # kill emulator
```

`boot` disables window/transition/animator scales for deterministic flows. For motion/animation
review or realistic frame stats restore scales manually (`adb shell settings put global
window_animation_scale 1`, `transition_animation_scale 1`, `animator_duration_scale 1`) and use
release build/physical device where possible; otherwise note the limitation. Always restore
font scale `1.0`, locale `reset`, rotation `reset`, network `online`, resize `reset` at the end.

`doctor` prints each AVD's API level. Project `minSdk=31`, local AVDs are API 36/37: for release
coverage test once on an API 31 device/AVD if available, otherwise mark API 31 as UNVERIFIED and
recommend it as a release check (do not silently treat API 37 testing as minSdk coverage).

## Maestro flows

Maestro 2.x is installed (`maestro --version`) and works on all three AVDs. Put temporary flows in
`$AUDIT_OUT/flows/` (never commit). Validate syntax before running:

```bash
maestro check-syntax "$AUDIT_OUT/flows"
maestro --udid <serial> test --test-output-dir "$AUDIT_OUT/maestro" "$AUDIT_OUT/flows/01-flow.yaml"
```

Minimal flow:

```yaml
appId: kolmachikhin.alexander.breakbadhabits
---
- launchApp                  # add clearState: true to wipe data for a fresh scenario
- assertVisible: "You have no bad habits!.. Or do you?"
- takeScreenshot: 01-dashboard-empty
- tapOn: "Add habit"         # prefer visible text; assert it exists first
- inputText: "Smoking"
- hideKeyboard
- takeScreenshot: 02-habit-edit-filled
- back
```

Notes:
- There are no `testTag`s and `NoContentDescription` forbids content descriptions, so select by
  visible text or relative point (`tapOn: { point: "6%,9%" }`). Prefer text; use point only for
  icon-only controls and verify with a screenshot/hierarchy after. For raw `adb shell input tap`,
  derive coordinates from the UI tree (`ui` dump / `maestro hierarchy`), not from a screenshot;
  avoid edge swipes starting ~150-200px from the screen edge (accidental gesture back).
- If a target is missing, check whether the screen is scrollable and swipe/re-dump once before
  concluding it is absent.
- Useful commands: `launchApp`, `stopApp`, `clearState` (wipes data), `tapOn`, `longPressOn`,
  `inputText`, `eraseText`, `hideKeyboard`, `pressKey: Enter/Back`, `back`, `swipe` (direction +
  duration), `scrollUntilVisible`, `assertVisible`, `assertNotVisible`, `extendedWaitUntil`,
  `takeScreenshot`, `runFlow`. Run `maestro hierarchy` for raw accessibility tree when a selector
  is unclear.
- Screenshots from Maestro land under the test output dir; copy/rename the ones you cite into
  `$AUDIT_OUT/screens/` or use `"$DEV" screenshot` after the flow. Only cite artifacts created in
  this run; clear logs (`logs-clear`) before each scenario group so log/crash evidence belongs to it.
- Do not include real personal data; use synthetic habit names/comments. Never confirm a real
  purchase or upload to a store from a test flow.

## Platform toggles and checks (verified commands)

- Font scale: `"$DEV" font 1.5` (also `1.0`, `1.3`, `2.0`) → screenshot each changed screen;
  Activity handles `fontScale` via `configChanges`, so state should survive. Verify no clipping/
  overlap and controls reachable.
- App locale: `"$DEV" locale ru` / `"$DEV" locale en` / `"$DEV" locale reset` (uses
  `cmd locale set-app-locales`); screenshot changed strings in both languages. System locale change
  while app is open is an additional check (`settings put system system_locales` if supported).
- Rotation: `"$DEV" rotate landscape` / `portrait` / `reset` (locks via `wm user-rotation`).
  Check scroll position, focus, selection, top bar, dialogs/sheets, no clipped controls.
- Navigation mode: `"$DEV" nav gesture` / `threebutton` (toggles SystemUI navbar overlays). Test
  edge-to-edge insets, bottom padding, gesture back and 3-button bar overlap. Note: manifest sets
  `enableOnBackInvokedCallback=false`, so predictive-back animation is intentionally off — verify
  back/gesture-back behavior and no regression rather than requiring predictive-back animation.
- Network/offline: `"$DEV" network offline` (airplane mode) before cold start, during a flow and
  for remote-config refresh; verify startup does not block/crash, offline/error states are honest,
  unsent actions don't corrupt data, and restore/retry works after `"$DEV" network online`.
  Restore online even if the scenario fails.
- Window resize / narrow layout: `"$DEV" resize 720x1280` simulates a smaller window/narrow width
  (check reflow, state preservation, scroll/top bar, keyboard); restore with `"$DEV" resize reset`.
  Split-screen/freeform: drag app into split-screen manually if the AVD supports it; verify layout,
  insets, state restore; mark UNVERIFIED if not automatable. Fold hinge posture via
  `adb shell wm folded-area ...`/AVD fold UI or mark manual.
- Date/time/timezone edges: change device date/time and timezone (Settings or emulator UI;
  emulator may allow `adb shell date` only on debug images) around month/leap-year/year boundary
  and while app is open; check stage/day counters, calendar, `Ticks`, `AppTimeZone` captured at
  startup (a timezone change may require process restart — verify and report as edge behavior),
  validation "future time" errors. Restore automatic time/zone after.
- Cancellation/denial paths: cancel SAF file picker for import/export, deny/cancel widget pin or
  MIUI permission dialog, open paywall when store unavailable, perform actions without network;
  verify no crash, no stuck loading, no data change on cancel.
- IME status: `"$DEV" ime` prints `mInputShown`; to test keyboard: tap text field in Maestro,
  `takeScreenshot` while keyboard is visible (use `inputText` to open it, do not call
  `hideKeyboard` before screenshot), verify field + primary action are visible, press back once →
  keyboard hides without leaving screen, `hideKeyboard`, screenshot, check layout restored
  (`adjustResize` + insets).
- Process death / activity recreation:
  - "Don't keep activities": `adb shell settings put global always_finish_activities 1`, run
    navigation + background/foreground, verify screen/state restores; reset to `0`.
  - Kill background process: open nested screen, press Home (`input keyevent KEYCODE_HOME`),
    `adb shell am kill <pkg>`, relaunch or open from recents, verify restoration of navigation/
    state or intentional behavior; logcat crash check.
  - Rotate/font change with form/sheet open; check draft preserved or intentional behavior.
- Deep links: extra key `habit_id`; cold: `am force-stop <pkg>` then
  `am start -W -n <pkg>/<activity> --es habit_id <value>`; warm: same while running. Test valid
  UUID (create a habit, pull debug DB with `adb exec-out run-as <pkg> cat databases/breakbadhabits.db
  > "$AUDIT_OUT/db.sqlite"`, read habit id via sqlite3/python), invalid UUID, nonexistent habit,
  repeated extra delivery, huge string, missing extra. Expected: valid opens details; invalid/
  missing is ignored; deleted habit returns gracefully to dashboard.
- Widgets: exercise config/pin screens through app navigation and widget screenshots where
  possible; actual launcher placement/widget resize/update and MIUI pinning require launcher UI —
  do if feasible via Maestro/launcher, otherwise mark UNVERIFIED with manual steps. Security test:
  try launching exported `HabitsAppWidgetConfigActivity` with missing/bogus appwidget id/extras
  via `am start` and confirm no crash/data grant.
- Data upgrade/migration: if a previous released APK (same signing key as the build you install)
  is available, install old APK → seed data → install current over it (`adb install -r` current) →
  launch, verify habits/events/premium/widgets preserved and no crash. If no previous APK/keys are
  available locally, mark UNVERIFIED and note it as a release-blocking manual check when DB schema
  or migrations changed.
- Import/export: create export via Settings → data section, use system picker to save/share if
  automatable; test import of valid and malformed backup (save file to Downloads on emulator via
  `adb push` and pick it), verify validation/no partial corruption. If SAF picker blocks
  automation, mark UNVERIFIED with exact manual steps.
- Store-specific: googleplay debug has Play review/update SDKs; rustore debug has RuStore
  pay/review/update and pay scheme. Test flavor-specific screens compile/launch (install both
  flavors when switching). Real billing requires store accounts — never fake success; list as
  UNVERIFIED manual test.

## Test data recipes and exact boundaries

Use synthetic data only and reset (`"$DEV" reset`) between independent scenario groups. Exact
project limits from code:
- `HabitsRules.MaxHabitNameLength = 30`; `HabitsRules.MaxEventCommentLength = 1000`;
  `HabitsRules.MaxEventCount = 99999`.
- Free habit limit = 3 (`HabitLimitOfferCard.kt: FreeHabitLimit = 3L`): adding the 4th habit on a
  non-premium state triggers `HabitLimitPremiumDialog`.
- Duplicate habit name validation exists (`AlreadyUsed`); empty/whitespace name → `Empty`.
- Event time range cannot be in the future (`HabitEventRecordTimeRangeError`);
  backup format version is validated (older/newer/malformed).

Recipes (create via Maestro flow or UI so DB stays consistent):
1. **Fresh/empty**: `reset` → dashboard empty state.
2. **Boundary habit**: create names `"A"*30` (accepted), try `31` (rejected/clamped), duplicate
   same name (error), blank name (error). Check card wrapping with 30 chars at fontScale 2.0.
3. **Free limit / paywall**: create 3 habits → add 4th → limit dialog → open paywall; verify
   cancelling keeps state and 4th habit is not created.
4. **Many habits / long scroll**: create 5–10 habits (long names, different icons), reorder
   drag top↔bottom, scroll retention after details/back; check grid performance/hierarchy.
5. **Events/stages**: add events for a habit across day/month/year boundaries (including before
   midnight and near now), long comment 1000/1001 chars, custom duration boundaries; check
   calendar/histogram/risk map and date/time formatting.
6. **Import/export**: export fresh data, corrupt/truncate JSON in a copy, import malformed/old/
   newer-format/duplicate-id files; verify rejection without partial DB damage.
7. **Premium/store**: use debug flavor states available (unavailable store, fake previews in
   previews only); never grant premium by editing purchase state — mark real billing UNVERIFIED.

## Failure, flake, freshness and time-box protocol

- Clear logcat before a scenario group (`logs-clear`). Evidence is only this run's files.
- On failure capture screenshot + `ui` + `logs` immediately, mark FAIL, reset state, then rerun
  once from clean state to classify deterministic bug vs flake. If the rerun passes, record
  `FLAKY` with both evidence sets; never silently retry until green.
- Keep an exploratory pass time-boxed (e.g. 15–30 min) on the highest-risk changed flow with a
  written charter (target, heuristics, notes as you go, convert findings to scenarios/tests).
- Any crash/ANR during a flow is a Blocker; do not continue on corrupted state — capture evidence,
  restart/reset, continue remaining scenarios.

## Internal checks and human-readable presentation entry per scenario

Keep the raw evidence below for your own verification only; the presentation shows a plain-Russian
scenario card and screenshots, never these file paths:
1. Scenario name mapped to changed behavior; device/state in human words (e.g. "Телефон Pixel 7 ·
   Android 17 · русский · шрифт 200% · альбомная").
2. Before/after screenshots in `$AUDIT_OUT/screens/` inspected with `ReadMediaFile`; give each a
   human caption ("что видно на скриншоте"), never a filename; record what you saw in `actual`
   ("Что произошло").
3. UI tree dump + `ui_tree_audit.py` output in `$AUDIT_OUT/reports/` for touch targets/labels —
   internal backing for UI findings; translate finding to `impact`/`fix` + optional `where`.
4. Logs (`logs <name>`): crash/ANR clean, LeakCanary check, sensitive log scan — internal backing;
   do not paste `logs/...`, `.db`, `logcat` or `LeakCanary` strings into presentation fields.
5. Result PASS / FAIL / FLAKY / UNVERIFIED written to `presentation-data.json`; the UI renders
   "Работает / Есть проблема / Нестабильно / Не проверено".

When a flow needs a specific device (tablet/fold), stop the current emulator or boot sequentially:
`"$DEV" stop; "$DEV" boot Pixel_Tablet; "$DEV" install googleplay; ...`. Do not run two AVDs
concurrently unless you explicitly pass `--udid`.
