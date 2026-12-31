# Emulator runtime verification

Runtime execution guide for the `android-emulator-qa` skill. Use it for standalone requests to run
or reproduce Break Bad Habits scenarios on an Android emulator/device, and as the runtime track
invoked by `release-audit`. All commands are for the local Android SDK/AVDs verified on macOS
(`ANDROID_HOME` default `$HOME/Library/Android/sdk`); `device.sh` resolves paths itself. Read
`SKILL.md` first and read `AGENTS.md` before acting.

Scenario source:
- Standalone: derive only the scenarios explicitly requested by the user. Do not expand into a
  full release audit or unrelated flows.
- Invoked by `release-audit`: consume the supplied scope/scenario plan (changed flows, requested
  edge cases, `AUDIT_OUT` directory) and execute that plan without inventing extra scope.

## Device helper

`.agents/skills/android-emulator-qa/scripts/device.sh` uses `AUDIT_OUT` (default
`build/android-emulator-qa/current`; release-audit overrides it with
`AUDIT_OUT=build/release-audit/<run-id>`) and the app constants
(`PKG=kolmachikhin.alexander.breakbadhabits`,
`ACTIVITY=epicarchitect.breakbadhabits.MainActivity`). Artifacts stay under `$AUDIT_OUT` in the
standard layout `screens/`, `ui/`, `logs/`, `reports/`, `flows/` (plus `db/` and `maestro/` when
used).

Bash tool calls run in fresh shells, so `export AUDIT_OUT=...` does not persist between calls.
Prefix every command with the explicit environment (or run a whole scenario group in one shell
command after exporting):

```bash
# Fresh-shell form: works from any new Bash call with no retained exports.
AUDIT_OUT="$PWD/build/android-emulator-qa/current" \
  .agents/skills/android-emulator-qa/scripts/device.sh doctor

# One-shell group: after these two lines, every command in the same shell inherits both.
export AUDIT_OUT="$PWD/build/android-emulator-qa/current"
DEV=.agents/skills/android-emulator-qa/scripts/device.sh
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
"$DEV" status                       # foreground, font, locale, network, rotation, IME, display
"$DEV" stop                         # kill emulator
```

Any later command or block that reads `$AUDIT_OUT` (screenshots, `mkdir`, Maestro copy/check/run,
DB snapshot, `status | tee`) needs the same explicit `AUDIT_OUT=...` in a fresh shell or must run
in the same exported shell group.

`boot` waits for `sys.boot_completed` plus practical readiness: package manager responds
(`pm path android`), activity manager responds (`am get-current-user`), a focused window exists,
and `uiautomator dump` succeeds. It uses the existing `WAIT_BOOT_SECONDS` budget and fails
explicitly with the last readiness stage; this avoids immediate install/uiautomator errors while
the system is still starting. `boot` only targets `emulator-*` serials: it never auto-selects or
changes settings on a non-emulator device, and refuses a non-emulator `ANDROID_SERIAL`. After boot
or reuse it sets window/transition/animator scales to `1`, so transitions, Compose animations and
motion checks run with real animation timing by default. If a deterministic non-motion flow needs
animations off temporarily, set the three scales to `0` and restore them to `1` before finishing.

`screenshot` captures the active built-in display: when `screencap -d` is supported it resolves a
physical display id from `dumpsys SurfaceFlinger --display-id` (needed on foldables, where plain
screencap can emit text warnings instead of a PNG). It writes to a temp file, validates the PNG
signature and nontrivial size, and replaces the final PNG only after validation. An explicit
numeric display id is accepted as the second argument
(`"$DEV" screenshot fold-home 4619827259835644672`); inspect ids with `adb shell screencap -h`
and `adb shell dumpsys SurfaceFlinger --display-id`.

Always restore device state at the end in this order, save the status after resets, then stop:

```bash
"$DEV" font 1.0
"$DEV" locale reset
"$DEV" rotate reset
"$DEV" network online
"$DEV" resize reset
"$DEV" status | tee "$AUDIT_OUT/reports/status-after-reset.txt"
"$DEV" stop
```

`status` includes font scale, animation scales, app locale, network (`airplane-mode`), rotation,
IME and display size/density; the saved `status-after-reset.txt` is cleanup evidence that
online/locale/rotation/font/size were restored before shutdown and animations remain enabled.

`doctor` prints each AVD's API level. Project `minSdk=31`, local AVDs are API 36/37: for release
coverage (or any API 31 request) test once on an API 31 device/AVD if available, otherwise mark API
31 as UNVERIFIED and recommend it as a release check (do not silently treat API 37 testing as
minSdk coverage).

## Maestro flows

Maestro 2.x is installed (`maestro --version`) and works on all three AVDs. Put temporary flows in
`$AUDIT_OUT/flows/` (never commit). Validate syntax before running:

```bash
maestro check-syntax "$AUDIT_OUT/flows"/*.yaml
maestro --udid <serial> test --test-output-dir "$AUDIT_OUT/maestro" "$AUDIT_OUT/flows/01-flow.yaml"
```

Minimal flow:

```yaml
appId: kolmachikhin.alexander.breakbadhabits
---
- launchApp                  # add clearState: true to wipe data for a fresh scenario
- assertVisible: "You have no bad habits!.. Or do you?"
- takeScreenshot: 01-home-empty
- assertVisible: "To add a habit, tap the “+” button in the top left corner."
- tapOn: { point: "7%,9%" }  # add icon; coordinates derived from Pixel 7 UI tree
- assertVisible: "Habit name"
- tapOn: { point: "60%,18%" } # name EditText; placeholder text is duplicated below
- inputText: "Smoking"
- hideKeyboard
- takeScreenshot: 02-habit-edit-filled
- back
```

## Reusable create-habit template

`.agents/skills/android-emulator-qa/assets/flows/create-habit.yaml` is a self-contained template for the
known English empty-home UI on Pixel 7 (1080x2400). The add control is icon-only, and the
`Enter a name` placeholder is duplicated in the requirement footer, so the template uses relative
points derived from that phone's UI tree: `7%,9%` for add and `60%,18%` for the name `EditText`.
Copy it into the run's `flows` directory; never run the asset in place or commit the copy:

```bash
mkdir -p "$AUDIT_OUT/flows"
cp .agents/skills/android-emulator-qa/assets/flows/create-habit.yaml \
  "$AUDIT_OUT/flows/01-create-habit.yaml"
maestro check-syntax "$AUDIT_OUT/flows"/*.yaml
maestro --udid <serial> test --test-output-dir "$AUDIT_OUT/maestro" \
  "$AUDIT_OUT/flows/01-create-habit.yaml"
```

Known initial state required by the template: `googleplay` debug build installed, Pixel 7 at
1080x2400, English app locale (`"$DEV" locale en`, or `reset` with an English system locale), and
clean app data (`launchApp` uses `clearState: true`). The template asserts the empty home text
`You have no bad habits!.. Or do you?` and the add-hint text before tapping the add icon, asserts
`New habit`/`Habit name` before focusing the input by point, inputs `Smoking`, hides the keyboard,
asserts `Save` before tapping it, asserts the saved `Smoking` card and takes a screenshot. On any
other window size, derive fresh points from that run's UI tree before using the template.

- **Syntax check:** run `maestro check-syntax "$AUDIT_OUT/flows"/*.yaml` after copying/editing;
  it takes flow file paths and does not boot or connect to a device.
- **Assert before action:** use `assertVisible` for the target text/control or a unique screen state
  before every `tapOn` (and after save) so an unexpected screen/selector fails at the precondition
  instead of tapping blind coordinates. For icon-only controls and ambiguous placeholders, use the
  UI-tree-derived point for the known window size and re-derive it when that size changes.
- **Harness/selector failures vs app FAIL:** if Maestro fails because the device is not ready or
  unlocked, the locale/initial state is wrong, the selector is missing/ambiguous, or a precondition
  was not met (for example `Enter a name` absent because the app was not on the fresh home),
  treat it as a harness/precondition failure: capture a screenshot/hierarchy, repair the
  precondition once (`reset`, locale, navigation, or a verified selector update for an intentional
  UI change), and rerun. If preconditions are met and the app's expected behavior/assertion fails,
  that is an app `FAIL`; capture evidence and follow the failure/flake protocol below. Do not
  silently retry app scenarios until green.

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

## Edge-case matrix (risk-based per changed flow)

The matrix is risk-based per changed flow, not a full Cartesian product of every toggle × device
× locale × orientation × lifecycle state. Start from what the diff can break, choose the relevant
high-risk checks, and record coverage explicitly:

- For UI changes, the project baseline still applies: cover the changed screens/controls at font
  scale `1.0/1.3/1.5` (N/A with reason for non-UI changes; scales above 1.5, for example 2.0, are
  outside the required matrix), different window sizes/adaptive
  layouts (phone, landscape, narrow `resize 720x1280`, tablet/fold when relevant), fold posture
  where simulatable, keyboard/IME for text inputs, gesture and 3-button navigation/cutout, EN/RU
  for changed strings, and scroll/focus/selection/top-bar retention. Apply these to the changed
  screens rather than repeating every unrelated scenario across all devices.
- Combine dimensions only where the interaction is realistic or high-risk (for example, a changed
  dialog at fontScale 1.5 in RU/landscape, or a form with the keyboard open on a fold/tablet);
  check independent dimensions separately instead of multiplying every cell.
- Match checks to the change: DB/persistence changes need fresh/boundary/reset checks, network
  changes need offline/online/error paths, lifecycle-sensitive state needs rotation/process
  death/background-foreground, and date/stage logic needs boundary dates/timezones.
- For a related edge-matrix item or platform check that you intentionally exclude from a flow,
  record `N/A` with the reason (e.g. `N/A — the changed confirmation dialog has no text input`).
  Unrelated items need no coverage rows. If an item applies but cannot be verified (no API 31
  device, physical fold hinge, real store account, etc.), record `UNVERIFIED` with the exact reason
  and manual step. Never silently omit a relevant high-risk case and never mark an unexecuted check
  PASS.
- Do not drop high-risk cases when relevant: crash/ANR, data loss/persistence, IME covering the
  primary action, clipping/overlap at fontScale 1.5/landscape/tablet/fold, state loss on
  rotation/process death, offline/error/cancel paths, and release/store-specific behavior.

## Platform toggles and checks (verified commands)

- Font scale: `"$DEV" font 1.5` (also `1.0`, `1.3`; 1.5 is the maximum required scale) → screenshot each changed screen;
  Activity handles `fontScale` via `configChanges`, so state should survive. Verify no clipping/
  overlap and controls reachable.
- App locale: `"$DEV" locale ru` / `"$DEV" locale en` / `"$DEV" locale reset` (uses
  `cmd locale set-app-locales`); screenshot changed strings in both languages. System locale change
  while app is open is an additional check (`settings put system system_locales` if supported).
- Rotation: `"$DEV" rotate landscape` / `portrait` / `reset` (locks via `wm user-rotation`).
  Check scroll position, focus, selection, top bar, dialogs/sheets, no clipped controls.
- Navigation mode: `"$DEV" nav gesture` / `threebutton` (toggles SystemUI navbar overlays). Test
  edge-to-edge insets, bottom padding, gesture back and 3-button bar overlap. The manifest enables
  predictive back (`enableOnBackInvokedCallback=true`): on API 34+ verify the edge-swipe gesture
  scales the current screen down with rounded corners and a small follow shift over the visible
  previous screen and keeps it visible even when the gesture is dragged to the end, cancels back to
  the current screen when released early, and slides the current screen out with a short fade only
  after release; on iOS the predictive back uses the Navigation 3 default slide-out (system-style
  swipe of the departing screen without scaling, clipping or corner rounding); a modal bottom sheet
  does not shrink during predictive back and only shifts down by 24 dp with the gesture progress,
  dismissing on release and returning on cancel; push/pop use the shared-axis transition on Android
  (300 ms slide of 30 dp with fade-out 100 ms and fade-in 255 ms after a 45 ms delay) and
  Navigation 3 defaults on iOS; on API 33 verify back still works without an in-app preview;
  3-button back uses the same pop transition.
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
  UUID (create a habit, pull the debug DB snapshot with the main DB plus WAL/SHM as described
  below, read habit id via sqlite3/python), invalid UUID, nonexistent habit, repeated extra
  delivery, huge string, missing extra. Expected: valid opens details; invalid/missing is ignored;
  deleted habit returns gracefully to home.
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
  flavors when switching). For active Premium and app-side purchase/restore behavior, use the
  external mock in `scripts/premium_mock.py` as specified below. Only actual store SDK/server
  transactions require store accounts and remain UNVERIFIED when unavailable.

## Test data recipes and exact boundaries

Use synthetic data only and reset (`"$DEV" reset`) between independent scenario groups. Exact
project limits from code:
- `HabitsRules.MaxHabitNameLength = 30`; `HabitsRules.MaxEventCommentLength = 1000`;
  `HabitsRules.MaxEventCount = 99999`.
- Duplicate habit names are allowed; Save is disabled for blank names; over 30 characters → too-long error.
- Event time range cannot be in the future (`checkHabitEventRecordTimeRange`);
  backup format version is validated (older/newer/malformed).

### Debug DB snapshot (main DB + WAL/SHM)

SQLite can keep committed rows in `-wal` and `-shm`; copying only `breakbadhabits.db` can miss
recent data or fail to open. Stop the app process (not `reset`, which clears data), then copy all
three files together under their original names so the local copy stays consistent. Re-copy all
three for every snapshot and remove stale local `-wal`/`-shm` when the source does not have them:

```bash
PKG=kolmachikhin.alexander.breakbadhabits
SERIAL="$(adb devices | awk 'NR > 1 && $2 == "device" {print $1; exit}')"
mkdir -p "$AUDIT_OUT/db"
adb -s "$SERIAL" shell am force-stop "$PKG"
for f in breakbadhabits.db breakbadhabits.db-wal breakbadhabits.db-shm; do
  if adb -s "$SERIAL" shell "run-as $PKG test -f databases/$f" >/dev/null 2>&1; then
    adb -s "$SERIAL" exec-out run-as "$PKG" cat "databases/$f" > "$AUDIT_OUT/db/$f"
  else
    rm -f "$AUDIT_OUT/db/$f"
  fi
done
test -s "$AUDIT_OUT/db/breakbadhabits.db"
sqlite3 "$AUDIT_OUT/db/breakbadhabits.db" '.tables'
```

`run-as` works on the debug build. Keep the `-wal`/`-shm` files next to
`$AUDIT_OUT/db/breakbadhabits.db`; SQLite reads them automatically when querying that path.

Recipes (create via Maestro flow or UI so DB stays consistent):
1. **Fresh/empty**: `reset` → home empty state.
2. **Boundary habit**: create names `"A"*30` (accepted), try `31` (rejected/clamped), duplicate
   same name (error), blank name (error). Check card wrapping with 30 chars at fontScale 1.5.
3. **Paywall**: open paywall from Settings; verify plans load, purchase/restore states and
   unavailable-store handling.
4. **Many habits / long scroll**: create 5–10 habits (long names, different icons), reorder
   drag top↔bottom, scroll retention after details/back; check grid performance/hierarchy.
5. **Events/stages**: add events for a habit across day/month/year boundaries (including before
   midnight and near now), long comment 1000/1001 chars, custom duration boundaries; check
   calendar/histogram/risk map and date/time formatting.
6. **Import/export**: export fresh data, corrupt/truncate JSON in a copy, import malformed/old/
   newer-format/duplicate-id files; verify rejection without partial DB damage.
7. **Premium/store**: activate the external debug-only Premium mock, execute premium features and
   purchase/restore outcomes through the real UI, then stop it and reset app data before ordinary
   scenarios. Do not mark these app-side cases UNVERIFIED only because a store account is absent.

## PremiumStore and purchase mock

`scripts/premium_mock.py` generates an external `androidTest` source set and Gradle init script under
`$AUDIT_OUT/premium-mock/`. It adds no production source, test hook or dependency. The separate test
APK starts instrumentation after the real `Application` initialization, seeds the existing Room
`PremiumStatus`, replaces `infrastructure.PremiumStore`, and launches the real `MainActivity`. The
fake store mirrors the RuStore boundary: local month/year/lifetime products, DB-backed
`PremiumState`, async purchase, entitlement save on success, and restore from the same DB.

Use it whenever a requested scenario needs active Premium or app-side purchase behavior:

```bash
export AUDIT_OUT="$PWD/build/android-emulator-qa/current" # release-audit supplies its own directory
DEV=.agents/skills/android-emulator-qa/scripts/device.sh
PREMIUM=.agents/skills/android-emulator-qa/scripts/premium_mock.py
"$DEV" network online                       # RuStore providers can block during offline process start
python3 "$PREMIUM" install                  # builds/installs RuStore debug + separate test APK
"$DEV" reset                               # fresh synthetic app data
python3 "$PREMIUM" start --state active   # existing active entitlement
# Run settings/widget/navigation cases with Maestro/adb.

python3 "$PREMIUM" start --state free --outcome success
# Open the real paywall, select a plan, press Continue and verify premium becomes active.
python3 "$PREMIUM" outcome cancelled
# Other supported next outcomes: pending, failed, success.
python3 "$PREMIUM" stop
"$DEV" reset                               # remove mock state before non-mock scenarios
```

- `start --state active|free|preserve` seeds or preserves the entitlement; `--outcome` sets the first
  purchase result and rewrites any outcome left by a previous run. `outcome
  success|cancelled|pending|failed` changes the next result in the current continuous session without
  editing app data directly. For independent cases, prefer a fresh `start --state free --outcome ...`. The command waits until the
  app's `MainActivity` is actually foreground and fails explicitly if another activity blocks it.
- Dismiss any one-time emulator/account setup screen and rerun `start` if it becomes foreground.
  After the app is visible, apply offline/online or other device toggles required by the scenario.
- Do not use Maestro `launchApp` with `clearState: true`, ordinary `device.sh launch`, `startup`, or
  `reset` while the mock is needed: a process outside instrumentation loses the replacement. Assert
  the current screen before each action instead. Restart with `premium_mock.py start` for a new case.
- Execute both active entitlement and free → purchase → active. Where relevant, verify cancelled,
  pending and failed outcomes, loading/double-tap behavior, restore, and that unsuccessful outcomes
  do not unlock premium. Pending intentionally keeps the purchase CTA disabled; after verifying its
  dialog, restart with `start --state free --outcome ...` for another purchase outcome instead of
  tapping the disabled CTA. Capture the visible result and `QaPremium` log lines.
- Keep generated source/init files and screenshots under `$AUDIT_OUT`; include them in internal case
  artifacts. Visible case steps/device text must say "тестовый магазин" so a mocked PASS cannot be
  mistaken for a real store transaction.
- A mock PASS verifies app-side products/state transitions/UI/premium features. Actual SDK purchase
  windows, accounts, payment authorization and server entitlement remain UNVERIFIED when no test
  store account is available. Never claim those external checks from mock evidence.

Helper tests: `python3 -m unittest discover -s .agents/skills/android-emulator-qa/tests -v`.

## Failure, flake, freshness and time-box protocol

- Clear logcat before a scenario group (`logs-clear`). Evidence is only this run's files.
- On failure capture screenshot + `ui` + `logs` immediately, mark FAIL, reset state, then rerun
  once from clean state to classify deterministic bug vs flake. If the rerun passes, record
  `FLAKY` with both evidence sets; never silently retry until green.
- A broken selector, missing navigation precondition or unavailable tooling is a harness failure:
  fix the flow/setup once and do not label it an app defect without app evidence.
- Keep an exploratory pass time-boxed (e.g. 15–30 min) on the highest-risk changed flow with a
  written charter (target, heuristics, notes as you go, convert findings to scenarios/tests).
- Any crash/ANR during a flow reached through normal supported usage is a Blocker; do not continue
  on corrupted state — capture evidence, restart/reset, continue remaining scenarios. A crash that
  appears only from hand-crafted or lab-only data the app cannot produce (for example a backup JSON
  with an impossible timestamp) follows the release relevance filter in
  `release-audit/SKILL.md` and is not a release defect.

## Multi-device sequencing

When a flow needs a specific device (tablet/fold), stop the current emulator or boot sequentially:
`"$DEV" stop; "$DEV" boot Pixel_Tablet; "$DEV" install googleplay; ...`. Do not run two AVDs
concurrently unless you explicitly pass `--udid`.

## Per-case output contract

Produce one record per requested scenario, whether executed or not. This is the standalone final
summary format and the handoff back to `release-audit`. Do not create a new results schema or
results file; keep these fields in the final message (standalone) or return them to the caller
(release-audit).

Each case record contains:
- `id` — stable case id, unchanged across reruns (FLAKY keeps the same id).
- `title` — short human-readable scenario name tied to the requested behavior.
- `steps` — what was actually done, including device setup and synthetic data used.
- `expected` — expected behavior.
- `actual` — what happened, including what was visible on inspected screenshots.
- `device_state` — human words, not paths (e.g. "Телефон Pixel 7 · Android 17 · русский · шрифт
  150% · альбомная").
- `result` — `PASS`, `FAIL`, `FLAKY` or `UNVERIFIED`. `FLAKY` requires a failed attempt followed by
  a clean rerun that passed; `UNVERIFIED` requires the exact reason and manual step.
- `artifacts` — this-run paths relative to `$AUDIT_OUT` (`screens/...`, `ui/...`, `logs/...`,
  `reports/...`, `flows/...`, `db/...`, `maestro/...`) backing the record. For `FLAKY` include both
  the failed-attempt artifacts and the clean rerun artifacts.
- `commands` — exact `device.sh`/`adb`/`maestro` commands used for the case.

Evidence rules:
- Evidence must be fresh from this run only. Inspect screenshots with `ReadMediaFile` before marking
  visual behavior PASS and record what you saw in `actual`. UI-tree/label findings come from `ui`
  and `ui_tree_audit.py`; crash/ANR/LeakCanary checks come from `logs <name>`. Never claim a visual
  or runtime check you did not perform.
- Never fake or claim unavailable manual, account/store/billing, physical fold or API 31 checks:
  record `UNVERIFIED` with the exact reason and manual step. Never mark an unexecuted check PASS.
- Cleanup evidence: restore device state (`font 1.0`, `locale reset`, `rotate reset`, `network
  online`, `resize reset`), save `"$DEV" status | tee "$AUDIT_OUT/reports/status-after-reset.txt"`,
  then `"$DEV" stop`.
- For standalone runs, present these case records as the final summary, including the artifact
  paths and commands. Do not generate `presentation.html`, `presentation-data.json` or
  `evidence.json`.

**Release-audit integration:** when `release-audit` invokes this skill, the caller transfers each
record into `presentation-data.json` and `evidence.json` following the release-audit contract:
translate `title`/`steps`/`expected`/`actual`/`device_state` into plain-Russian presentation card
fields without raw artifact paths, `.db`, `logcat` or `LeakCanary` strings; map `result` to the UI
verdict; and write the same case `id` plus this-run relative `artifacts` to `evidence.json.cases`
(FLAKY uses `artifacts` for the failed attempt and `rerun_artifacts` for the clean rerun). The
caller owns those files; this skill does not fabricate a separate results schema or file.
