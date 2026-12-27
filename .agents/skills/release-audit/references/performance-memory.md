# Memory leaks, performance, ANR and stability audit

Use for the memory/performance track of `release-audit`. Static review uses
`.agents/skills/jetpack-compose-performance/SKILL.md` for Compose-specific rules; this file covers
release risk, leaks, startup, jank, and crash/ANR evidence.

## Static review

### Leak and lifetime risks
- Global/singleton state holding `Activity`/`Context`/View/lambda capturing screen state:
  `AppInfrastructure` `lateinit` singletons (`AppDatabaseFactory`, `AnalyticsOperator`,
  `PremiumStore`, `DataExporter`, `ReviewPrompter`, `AppUpdateHandler`, `AppWidgetManager`),
  `Application` global variable, `AndroidAppDatabaseFactory`, `AndroidDataExporter`,
  `AndroidAppWidgetManager`, analytics. Most must only hold application context; verify.
- Activity listeners / callbacks attach-detach balance: `MainActivity.onResume` / `onPause` calls
  `ReviewPrompter.attach/detach`, `AppUpdateHandler.attach/detach`; verify every implementation
  (`GooglePlayReviewPrompt`, `RuStoreReviewPrompt`, `AndroidReviewPrompt`,
  `AppUpdateHandlerImpl`, googleplay/rustore variants) nulls references and cancels jobs/dialogs;
  verify `onDestroy` cleanup for any other listener, receiver, coroutine.
- Compose lifetime: `LaunchedEffect`/`DisposableEffect` keys and cleanup; `remember` capturing
  Activity/context; `rememberCoroutineScope` work after leaving screen; flows collected without
  lifecycle (check whether lifecycle-runtime-compose exists before demanding change; flag concrete
  background-work/crash risk); `snapshotFlow` collectors not cancelled; `Ticks` shared ticker and
  screens observing it (`collectAsState`/state reads) — repeated screen entries must not add
  collectors permanently.
- Coroutines: application scope for startup/background observers is expected; check exceptions
  don't kill scope unexpectedly (SupervisorJob present), jobs not duplicated on recomposition,
  cancellation propagated, blocking DB/file/JSON work not on main.
- Static/global caches: `HttpClient` singleton intended app lifetime; `BackupCache`/export cache
  files and in-memory bytes cleanup; bitmaps/drawables/painter resources; `remember` of large
  lists/calendar month data; widget views/PendingIntents recreated with `FLAG_UPDATE_CURRENT`
  (no accumulating intents).
- Native/resource leaks: streams/cursors/readers closed (`use`), file descriptors from export/
  import, Room DB lifecycle, `ContentResolver` streams, `Bitmap`/ImageBitmap large allocations.

### UI performance / jank risks
- Read and apply the Compose performance skill's categories (state/stability, layout, lazy lists,
  graphics, effects/threading, animation). Do not propose `@Stable`/`@Immutable` on collection
  models or `ImmutableList` replacements (the skill forbids these).
- Heavy work in composition or on main: sorting/formatting/merging large event lists in Composable
  body, date range/histogram/risk-map calculations per recomposition without `remember`/derived
  state, calendar cell generation, JSON/backup parsing, DB queries on main, regex in composition.
- Lazy grids/lists: stable keys, contentType, no nested scroll measurement problems, avoid
  `items` with unstable keys; dashboard reorderable grid performance with many habits.
- Layout: deep nesting, `fillMaxSize` under scroll, repeated expensive `drawWithCache`/blur-like
  gradients per item, `Brush`/`Shader` allocations in draw phase, unbounded `Column` instead of
  lazy for many items.
- Startup: `BreakBadHabitsApp.onCreate` initializes DB, analytics, SDKs, starts remote config
  network on IO, widget observers; check no blocking main-thread work, no disk/JSON parsing on main,
  remote config failure does not block startup; cold start measured with `am start -W`.
- R8/baseline profiles: release minify/shrink enabled; no baseline profile configured in repo
  (check before claiming); startup/jank on debug emulator is not representative — mention limits.

## Dynamic checks on emulator

Run these through `android-emulator-qa`, with
`DEV=.agents/skills/android-emulator-qa/scripts/device.sh` and the release audit's `AUDIT_OUT`.

Use debug build for LeakCanary/crash checks (`leakcanary-android` is debugImplementation). LeakCanary
2.14 logs to logcat tag `LeakCanary`; after navigation cycles wait a few seconds for GC/dump, then:

```bash
adb logcat -d -s LeakCanary:* | tail -n 200
# or inspect saved report:
"$DEV" logs <name>
grep -iE "leak|LeakCanary" "$AUDIT_OUT/logs/<name>-leakcanary.txt"
```

Leak trigger scenarios:
- clear logs first (`"$DEV" logs-clear`), then open each changed screen / dialog / bottom sheet,
  navigate back, repeat 10x (including habit editing, details with calendar/histograms/risk map,
  paywall, event sheet, settings, widget config/pin).
- rotate portrait/landscape and toggle font scale while screens are open; background/foreground
  10x; open/close deep link; trigger review/update handlers if reachable (without real store
  purchase); add/remove widget configuration if possible; use `"$DEV" resize 720x1280` then reset
  for a window-resize/open-close cycle.
- After each run check LeakCanary reports (`LeakCanary is running` is not proof of no leak; absence
  of `Leaked`/`Leaks` entries after the dumps is evidence, with wait time). Record dump wait time
  and any excluded system leaks honestly.

Memory growth baseline:
```bash
"$DEV" mem before
# run 10 navigation cycles
"$DEV" mem after
```
Compare `TOTAL PSS` / `TOTAL RSS` from `dumpsys meminfo <pkg>`; growth is suspicious only if it
does not plateau after GC/settle and correlates with repeated flow. Save raw meminfo files.
For a focused deep dive when growth is suspected, capture a Java heap dump with
`adb shell am dumpheap <pkg> /data/local/tmp/heap.hprof` (debug/profileable build) and pull it for
Android Studio Memory Profiler; if Simpleperf/Perfetto are available on the target, use them for
CPU/frame attribution — do not claim profiling data you didn't capture.

Crash/ANR:
- After every scenario group `"$DEV" logs <name>`: check crash buffer (`logcat -b crash`), app
  logcat for `FATAL EXCEPTION`, `AndroidRuntime`, `ANR in`, `am_anr` events, `dumpsys activity
  lastanr`. Any crash/ANR on a changed flow reached through normal supported usage is Blocker; a
  crash only on hand-crafted/lab-only data that the app cannot produce follows the release
  relevance filter in `SKILL.md`.
- Frame jank: `"$DEV" gfx-reset`, run scroll/animation flow, `"$DEV" gfx <name>` (`dumpsys gfxinfo
  framestats` summary: total frames, janky %, percentiles). On debug + software-GL emulator values
  are inflated and not a release benchmark; use them for relative comparison and flag real-device
  release measurement as UNVERIFIED unless run on release build/physical device.
- Startup: `"$DEV" startup` runs `am force-stop` + `am start -W` and prints TotalTime; measure
  several runs, compare baseline if available. Debug times are not release times.

## Severity guidance

- Leak on repeated normal flow, ANR, crash, OOM, blocking main-thread I/O at startup: Blocker or
  Critical depending on reachability.
- Measurable unbounded memory growth across repeated flow: Critical.
- Recomposition/state/lazy-list risk without measurement: Major (static risk) unless it causes
  visible jank in evidence.
- Test coverage and IDE previews are outside this release track; do not emit findings for them.

## Output

List: scenarios executed, leak/GC wait, PSS before/after, crash/ANR log excerpts, gfx frame stats,
commands run, static findings with `file:line`, and explicit limitations (debug vs release, emulator
GPU, LeakCanary coverage, unmeasured native memory).
