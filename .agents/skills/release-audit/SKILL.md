---
name: release-audit
description: >-
  Full pre-release audit for Break Bad Habits (Android + Compose Multiplatform): changed-flow
  scenarios on emulator, architecture/AGENTS.md review, UI/UX audit without a designer, edge cases
  (font scale, keyboard, rotation, fold/tablet, locales, process death, migrations),
  security/privacy, memory leaks, performance/ANR/crash, release/store readiness. Produces a
  self-contained HTML presentation of only changed flows with screenshots, cases and verdict, plus
  shared RU/EN store release notes for Google Play and RuStore (max 500 chars). Also generates an
  executable-by-AI fix plan for a separate session; fixes start only after an explicit user command
  and the later release audit is rerun manually. Use when the user
  asks to prepare for release, find all bugs before shipping, verify changed cases on emulator, or
  says "перед релизом", "финальная проверка", "проверь всё", "прогони эмулятор", "аудит перед
  релизом", "найди баги до релиза", "проверь UI/UX перед релизом", "проверь безопасность перед
  релизом", "проверь утечки перед релизом", "готово ли к релизу", "покажи презентацию изменений",
  "что изменилось перед релизом", "release audit". Run the full workflow when only one area is
  named in an explicit release context. For an isolated UI/UX, security or performance request
  outside release preparation, do only that requested task instead of starting the release audit.
---

# Release Audit

Act as the release QA engineer for this repository's solo developer. Find real, reproducible
defects before release and prove them with fresh internal evidence. The **only user-facing
deliverable is one self-contained `presentation.html`** in plain Russian; the developer will read
only this presentation before release and will not inspect logs, databases, screenshot folders,
JSON or reports. Never ask them to check artifact files. The generator also writes `fix-plan.md`
as a machine handoff for a separate AI session; it is not an additional human report. Creating the
plan does not authorize fixes: they start only when the user explicitly commands that plan to be
executed. The user later reruns release audit manually.

**Core rule: no claim without fresh internal evidence, but translate it into human language.**
A check is done only when you ran the command and read its output, or inspected a screenshot/UI
dump/log. A finding must be backed internally by a fresh check (`file:line`, output, screenshot),
but the presentation must explain it to the developer: what was tested, what happened, what it
means and what to do — never raw log/report/database filename dumps. Every executed case must also
have an entry in `$AUDIT_OUT/evidence.json` linking its stable case id to existing artifacts from
this run. The generator rejects executed cases without that internal link. The generator rejects raw
artifact references (`logs/...`, `reports/...`, `.db`, `.png`, `logcat`, `LeakCanary`) in visible
text. Code locations are allowed only in change `technical` ("Где в коде") and finding `where`.

**Project guardrails (read `AGENTS.md` before acting):**
- Read `git status --short` and `git diff` first. Do not touch foreign changes.
- Do not run git-mutating commands unless the user asks. Do not read or print `secrets.properties`,
  `local.properties`, `.env*`, keystores.
- Audit does not edit app code. If the user asks to fix findings, fix root causes per `AGENTS.md`,
  add a regression test and rerun `./gradlew check` plus affected scenarios for verification; old
  audit artifacts stay untouched and the user runs the next full audit manually.
- Audit helpers, skill files, `AGENTS.md`, Detekt config/custom rules and old audit artifacts are
  read-only during a fix session. If an app change makes them stale, report the need for a separate
  tooling task to the user; never expand an app fix into a tooling or policy update.
- Do not run an iOS build unless the user asks. iOS impact is checked statically (commonMain and
  iosMain/expect-actual consistency).
- Never claim a visual/UX check you did not perform. Inspect screenshots with `ReadMediaFile`.
- Keep artifacts in `build/release-audit/<run-id>/` (ignored by git). Never commit screenshots,
  flows, logs, or reports unless asked.

## Project facts

- Modules: `android-app` (Android shell, flavors `googleplay` and `rustore`), `multiplatform`
  (`commonMain` Compose Multiplatform UI/domain, Material 3 dark-only `AppTheme`, RU/EN resources),
  `detekt-rules-custom`.
- App id: `kolmachikhin.alexander.breakbadhabits`
  Activity: `epicarchitect.breakbadhabits.MainActivity`
- `MainActivity` is `singleTop`, `adjustResize`, handles config changes itself; deep link extra is
  `habit_id`; renderer draws edge-to-edge.
- Debug build includes LeakCanary and Compose tooling; release build has R8/shrink and signing.
- Key commands:
  - `./gradlew check` — Detekt (warnings as errors, custom rules), unit tests, Android lint for both flavors.
  - `./gradlew :android-app:assembleGoogleplayDebug :android-app:assembleRustoreDebug`
  - Debug APK: `android-app/build/outputs/apk/<flavor>/debug/breakbadhabits-*-<flavor>-debug.apk`
  - Release APK/bundle: `assembleGoogleplayRelease`, `assembleRustoreRelease`,
    `bundleGoogleplayRelease`, `bundleRustoreRelease`.
- Available AVDs: `Pixel_7_Concept` (phone, API 37, 1080x2400 @420), `Pixel_Tablet` (tablet,
  API 36, 2560x1600 @320), `Foldable_4-3_inner_display` (fold, API 37.2, 2688x2016 @420).
  Maestro 2.x and Android SDK are installed. `minSdk=31`: none of the local AVDs covers API 31 —
  if no API 31 device/AVD is available, list API 31 coverage as UNVERIFIED.
- Existing project skills to use when the topic requires depth:
  - `.agents/skills/design/SKILL.md` and `references/mobile-checklist.md` — design baseline.
  - `.agents/skills/jetpack-compose-performance/SKILL.md` — Compose recomposition/performance.
  - `.agents/skills/r8-analyzer/SKILL.md` — R8 keep rules and release config.
- Helpers in `.agents/skills/release-audit/scripts/`:
  - `device.sh` — emulator lifecycle, evidence capture, logs/mem/startup/gfx,
    font/locale/rotate/nav/network/resize toggles (see `references/runtime-emulator.md`).
  - `ui_tree_audit.py` — touch-target/label/offscreen audit of a uiautomator dump.
  - `artifact_audit.py` — deterministic APK audit (version, SDK, debuggable, backup, permissions,
    exported components, mapping/symbols).
  - `build_presentation.py` — builds the self-contained change-story presentation and the separate
    AI handoff `fix-plan.md` from `presentation-data.json` + `evidence.json` + screenshots (schemas in
    `assets/presentation-data.example.json` and `assets/evidence.example.json`).
  - `assets/flows/create-habit.yaml` — self-contained Maestro template with known preconditions
    and assertions before actions; copy it into the run's temporary flows directory.
  - `release_scope.py` — auto-detects the release boundary from git history (last commit that
    raised `versionCode`) and lists commits/files since it + working-tree app changes.
  - `store_notes_check.py` — validates RU/EN store release notes (500-char limit incl.
    whitespace, plain text, same structure, no internal terms/store names, one text for both
    Google Play and RuStore).

Skill regression tests (no Android SDK or emulator needed):
`python3 -m unittest discover -s .agents/skills/release-audit/tests -v`.

## Setup

Choose a run id and artifact directory, and keep it for the whole audit:

```bash
RUN_ID="$(date +%Y%m%d-%H%M%S)"
export AUDIT_OUT="$PWD/build/release-audit/$RUN_ID"
mkdir -p "$AUDIT_OUT"/{screens,ui,logs,reports,flows}
DEV=".agents/skills/release-audit/scripts/device.sh"
```

The presentation is the only deliverable. `screens/`, `ui/`, `logs/`, `reports/`, `flows/`,
`presentation-data.json`, `evidence.json` and `store-notes/` are internal working files in
`$AUDIT_OUT` used to build and validate the presentation; the user will not read them. Do not
generate `report.md`. Create `evidence.json` initially as `{"cases": {}, "coverage": []}`; its
schema is shown in `assets/evidence.example.json`.
Keep all presentation-visible text in plain Russian for the sole developer; no raw artifact paths
or command dumps in visible fields. Use human terms such as "экран покупки Premium" instead of
"paywall", and "проверка основных сценариев" instead of "smoke"; keep necessary tool names only in
`technical`/`where` or explain them in plain language.

## Workflow

### 0. Scope and test plan

1. Read `AGENTS.md`, `git status --short`, `git diff`, and recent commits. Do **not** ask the user
   which range to audit and do not require them to name a base.
2. Run the automatic scope detector:

   ```bash
   python3 .agents/skills/release-audit/scripts/release_scope.py
   ```

   Signal: the **last commit that raised `versionCode`** in `android-app/build.gradle.kts`
   (history of that file). Boundary = that commit; scope = relevant app changes in commits after
   the boundary (`boundary..HEAD`) + working-tree app changes. Non-app paths (`.agents/`, skills,
   docs such as `AGENTS.md`, tooling, design, build outputs) are ignored automatically; list them
   as excluded context, do not audit them. Record the boundary hash/subject, signal, commits and
   ignored paths in `presentation-data.json` (`commit`, `base`); mention any assumption in the
   presentation `summary` when it affects the developer's decision.
   - Use `--base <ref>` only if the user explicitly specifies a different base.
   - If the script prints `NO_RELEVANT_APP_CHANGES`, tell the user there are no app changes since
     the last versionCode bump and stop (unless they explicitly asked for a full-app regression).
   - If the script falls back to a tag/upstream/HEAD (no versionCode raise found), state that
     assumption in the presentation summary/commit+base fields instead of pretending it was the
     versionCode signal.
3. List every changed file from the detected scope and map each **user-visible behavior or
   cross-cutting change** to concrete scenarios. This list is the contract for "all changed cases":
   - happy path plus relevant boundary/max/min/empty/invalid input and rapid/double tap;
   - navigation in, back/close/dismiss, persistence after leaving and returning;
   - loading / empty / error / offline / disabled / premium-locked states that the change can affect;
     for changed conditional UI, build the whole-screen state × element matrix from `references/ui-ux.md`
     and include empty/populated contrast plus expected absences;
   - configuration changes, process death, deep link, widget, import/export and store flavors when
     related to the diff;
   - DB/schema/migration changes and data compatibility with the previous release;
   - shared-code changes that can break iOS compilation or behavior.
   Use exact project boundaries from `references/runtime-emulator.md` (name 30, comment 1000,
   event count 99999, free habit limit 3) and the test-data recipes there.
   Prioritize by **impact × likelihood**: crash/data loss/security/purchase/migration/core flow
   first, cosmetic last. Reserve a short time-boxed exploratory pass on the highest-risk changed
   area (charter: "explore X after change Y with boundary/interruption/config-change/rapid-input
   heuristics to find what scripted scenarios miss").
   Record risk-based coverage in `evidence.json.coverage`: each relevant dimension is `COVERED`
   with case ids, or `N/A`/`UNVERIFIED` with a concrete reason. Do not turn every dimension into a
   Cartesian product with every scenario; use the selection rules in `runtime-emulator.md` and keep
   all relevant high-risk cases mandatory. A consciously excluded related dimension gets `N/A`
   with a reason; unrelated dimensions need no rows. Unexecuted planned cases remain `UNVERIFIED`
   until fresh evidence exists. Never derive `expected` by restating the new implementation: use a
   user goal, existing product rule or explicit consistency decision. If presence of a new element
   is the only evidence that it belongs in a state, product intent is unverified and the case cannot
   be PASS.
   Also cover unchanged key flows for release regression with a focused smoke: dashboard, habit
   create/edit/delete, event record add/edit/delete, habit details/charts, paywall/free limit,
   settings, import/export, widget, deep link. Put these outcomes in `checks`; the change-story
   slides remain limited to changed areas. If a previous release APK/screenshots are available,
   include upgrade-with-data and visual comparison against them.
4. Run `./gradlew check` and record the result and failing output. Build both debug flavors:
   `./gradlew :android-app:assembleGoogleplayDebug :android-app:assembleRustoreDebug`.
   A red `check` or failed build is a release blocker; still finish the audit to get the full picture
   unless the build is completely broken.
5. Create the change ledger `$AUDIT_OUT/presentation-data.json` from this scope (copy the shape
   from `assets/presentation-data.example.json`): top-level app/version/commit/base/date/verdict/
   summary (use the boundary/commits from `release_scope.py`), one entry per changed
   user-visible behavior (`kind`, `title`, `why`, `what_changed`, `how_it_works`, `technical`,
   planned `screens` with `file` + human `caption`, `cases` with a stable unique `id`, `title`,
   `steps`, `expected`, `actual`, `device`, `result`, `screenshots`). Keep matching internal evidence
   in `$AUDIT_OUT/evidence.json` under the same case id. All visible text is plain Russian for the
   developer; `actual` describes what happened, not where to find logs. Fill cases/screens during
   Step 2 and findings/checks/unverified/manual_steps during Steps 3-4. Describe only changed
   places; if the change is non-UI (refactor/security/build), screenshots can be omitted and the
   "how it works now" + cases still explain the behavior.

### 1. Static audit (parallelizable)

Run these four reviews over the changed files first, plus a full-app pass for cross-cutting items.
Start the Gradle checks/builds and emulator boot as background work while these reviews run; keep
runtime execution and final synthesis in the main thread. If subagents are available (this repo's
`AGENTS.md` allows them), delegate the independent static tracks using the ready briefs and common
output contract in `references/subagent-briefs.md`; require each to return findings with `file:line`,
severity, evidence, and reasoning (internal input for you). Reject findings without evidence, then
translate confirmed findings into human-readable presentation fields.

| Track | Read | Focus |
|---|---|---|
| Architecture & rules | `references/project-rules.md` | AGENTS.md compliance, layers/entities, state ownership, navigation, DB/migrations, async, platform boundaries, tests, previews, locale parity |
| Security & privacy | `references/security.md` | OWASP MASVS adapted to this app: manifest/components, intents/deep links, storage/backup/export, network, logging, payments, widget, permissions, R8, Play/privacy |
| UI/UX & edge cases | `references/ui-ux.md` | Spacing/alignment/typography, states, touch targets, keyboard, rotation/config change, scroll/state retention, locale/font scale, adaptive layouts, accessibility, copy, paywall UX |
| Memory & performance | `references/performance-memory.md` | Leak risks, listener/coroutine/global state lifetimes, Compose performance via sibling skill, ANR/main-thread work, resource leaks, startup/jank |

Static findings do not replace runtime proof when the behavior is observable on a device. Mark
which findings still need runtime confirmation. Do not turn generic best practices, unreachable
platform quirks or hypothetical races into fixes. Each finding needs a reachable failure or a current
project-rule violation; one finding covers one defect/policy, not a bundle of unrelated preferences.

Run the **Last Arch release gate** from `references/project-rules.md` as a distinct architecture
pass over the complete diff. Save its entity/payload accounting and simplification review in
`$AUDIT_OUT/reports/last-arch.txt`, add a `Last Arch` row with non-empty entity/violation counts to
`checks`, and link every confirmed violation to a Major+ finding. The generator requires the report;
READY additionally requires this row to be PASS. Passing Detekt does not replace this review.

### 2. Runtime audit on the emulator

Read `references/runtime-emulator.md` before starting. Use `scripts/device.sh`:

```bash
"$DEV" doctor
"$DEV" boot Pixel_7_Concept          # headless; reuses a connected device
"$DEV" install googleplay
"$DEV" reset
"$DEV" launch
```

For every scenario from step 0:
1. Clear stale logs before the scenario group: `"$DEV" logs-clear`. Execute the scenario on a
   debug `googleplay` build with Maestro flows (in `$AUDIT_OUT/flows`) or adb; compute adb tap
   coordinates from the UI tree, not screenshots, and avoid screen-edge swipes (gesture back).
2. Capture fresh evidence from this run: `"$DEV" screenshot <name>` and `"$DEV" ui <name>`,
   inspect the screenshot with `ReadMediaFile`, and check the UI tree report. Never cite an old
   screenshot/artifact from a previous run.
3. Execute the risk-based coverage recorded in `evidence.json.coverage` and the relevant toggles
   from `references/runtime-emulator.md`: font scale 1.0/1.3/1.5/2.0, orientation, keyboard, RU/EN,
   state retention, lifecycle, tablet/fold, navigation modes, offline, narrow window, date/time and
   cancellation paths are selected according to the changed behavior. A consciously excluded related
   dimension gets `N/A` with a reason; every relevant but unavailable one needs `UNVERIFIED` with
   manual steps. Also do the short exploratory pass from step 0.
4. For each scenario record PASS / FAIL / UNVERIFIED in `presentation-data.json`. Before marking an
   executed result, add `evidence.json.cases[<id>]` with `artifacts` (paths relative to `$AUDIT_OUT`)
   and optionally the executed `commands`. Every referenced artifact must exist and belong to this
   run. `UNVERIFIED` needs an honest reason in visible `actual`, not fabricated evidence.
5. **Failure/flake protocol:** on failure, first capture screenshot + UI dump + `"$DEV" logs <name>`
   immediately (so crash/ANR evidence is not lost), then reset state. Rerun once from clean state
   only to classify deterministic bug vs flake; if it passes on rerun, record `FLAKY` with the first
   attempt in `artifacts` and the rerun in `rerun_artifacts`. Never retry silently until green.
   A broken selector, missing navigation precondition or unavailable tooling is a harness failure:
   fix the flow/setup once and do not label it an app defect without app evidence.
6. Check logs after each scenario group: `"$DEV" logs <name>` — no crash, no ANR, no LeakCanary
   leak, no sensitive data in logcat.
7. API coverage: test on an API 31 device/AVD too if available (minSdk=31); the local AVDs are
   API 36/37. If API 31 is not available, mark it UNVERIFIED — do not imply minSdk coverage.
8. Clean up device state at the end: `"$DEV" font 1.0`, `"$DEV" locale reset`,
   `"$DEV" rotate reset`, `"$DEV" network online`, `"$DEV" resize reset`. Save the resulting
   `"$DEV" status` output in `$AUDIT_OUT/reports/status-after-reset.txt`, verify it, then run
   `"$DEV" stop`.

Presentation material while testing:
- For each changed behavior capture a small curated screenshot set, not random clicks: initial
  state, the key interaction/result, and the important edge state (keyboard, fontScale 2.0,
  RU/EN, error/empty/premium, landscape/tablet if relevant). Use `"$DEV" screenshot <name>`,
  inspect every PNG with `ReadMediaFile`, and put all cited screenshots into
  `$AUDIT_OUT/screens/`. Every screenshot needs a human caption saying what the user sees —
  the generator requires captions and never shows file names.
- Fill `presentation-data.json` cases directly in plain Russian: `steps` ("что делали"),
  `expected` ("что должно было быть"), `actual` ("что произошло на самом деле"), `device` in
  human terms (e.g. "Телефон Pixel 7 · Android 17 · русский · шрифт 200% · альбомная"),
  `result` `PASS/FAIL/FLAKY/UNVERIFIED` (UI shows "Работает / Есть проблема / Нестабильно /
  Не проверено"), and screenshots with captions. **Never** put log/DB/file paths, commands,
  `logcat`, `LeakCanary` or screenshot filenames into these fields — keep internal artifacts
  only for your own verification. Every changed behavior needs at least a happy case and its
  key edge case(s). Do not invent cases that were not executed; mark unverified ones honestly.
- Only changed areas belong in the presentation; a screenshot of an unchanged screen is allowed
  only as context for a changed flow (e.g. entry point before the changed dialog).

Impossible or account-dependent steps (real purchase, store upload, physical fold hinge if AVD
cannot simulate, Play Console forms) are listed as **UNVERIFIED** with exact manual steps. Never
fake them.

### 3. Release and store readiness

Read `references/release-readiness.md` and run its checklist: version bump, both flavors, release
build + R8 mapping, lint, merged manifest/permissions/exported components, debug-only code excluded,
R8 rules via `r8-analyzer`, release smoke on emulator, localization parity, privacy/data safety,
store listing and widget metadata, store release notes (Step 5), permissions justification,
rollout/rollback plan. Run the
deterministic artifact audit on every release APK and record output + SHA-256:

```bash
python3 .agents/skills/release-audit/scripts/artifact_audit.py \
  android-app/build/outputs/apk/googleplay/release/breakbadhabits-*-googleplay-release.apk
python3 .agents/skills/release-audit/scripts/artifact_audit.py \
  android-app/build/outputs/apk/rustore/release/breakbadhabits-*-rustore-release.apk
```

For AAB (no local bundletool) inspect with bundletool if available/installed by user or mark
manifest inspection of AAB as UNVERIFIED. Verify release APK installs and passes smoke on a fresh
emulator. Keep raw command output internally and translate the result into human `checks` rows.

Versioning nuance: `release_scope.py` sets the boundary at the last commit that raised
`versionCode` (the previous release). If current `versionCode`/`versionName` still equal that
boundary value, treat "bump version + rebuild + re-run artifact audit" as a pending manual
pre-release step in `manual_steps`, not as a Blocker finding by itself. Flag Blocker only if the
user claims artifacts are ready for store upload or an explicit bump duplicates a published store
version.

### 4. Findings, checks and verdict (all inside the presentation)

Deduplicate findings across tracks and classify severity internally:

- **Blocker** — crash, ANR, data loss/corruption, migration failure, security breach/privacy leak,
  release build broken or R8 crash, store rejection risk, `./gradlew check` red.
- **Critical** — broken changed flow, unusable screen at common state, severe UI/UX defect
  (overlapping/clipped content, keyboard hides the only action, lost state), leak on repeated flow.
- **Major** — noticeable UX/edge-case bug, accessibility/touch-target problem, substantial
  inconsistency, non-critical performance issue, missing test for changed logic, confirmed Last Arch
  violation. Last Arch violations are never downgraded to Nit merely because runtime behavior passes.
- **Minor** — small visual/copy/spacing inconsistency, low-risk cleanup.
- **Nit** — optional polish.

Do **not** write `report.md`; put all results directly into `$AUDIT_OUT/presentation-data.json`
(the presentation is the sole deliverable):
- `summary`: 2–4 plain-Russian sentences for the developer: what changed, can it ship, what
  blocks or worries.
- `findings`: each `{id, severity, area, title, impact, execution, fix, test, allowed_paths?,
  non_goals?, case_ids, check_names, where?, status}`. `area` is human Russian ("Интерфейс",
  "Надёжность", "Безопасность", "Релиз"); `impact` explains the reachable user/release cost.
  `execution` deliberately routes the finding:
  - `fix`: a confirmed app defect with a minimal direct correction. Use only when the evidence and
    desired behavior are clear enough to execute without a policy/product decision.
  - `decision`: naming, Detekt policy, product intent, public contract or architecture trade-off.
    State the question and options; do not execute it as an app fix.
  - `tooling`: a needed change to `.agents`, audit helpers/references, CI, Detekt config or custom
    rules. It is reported separately and is never part of the app-fix command.
  - `optional`: Minor/Nit cleanup, polish or non-reproduced hardening. The generated plan lists it
    for awareness but does not ask the executor to implement it. Use `fix` for Minor/Nit only when
    the user explicitly requested that class of cleanup.
  `fix` is the desired behavioral correction, not a license to prescribe a new layer or mechanism.
  `test` is a concrete regression check through an existing suitable boundary, without making a
  symbol public solely for testing. For `fix`, `allowed_paths` is a non-empty minimal list of
  workspace-relative app files/directories that may change; the generator rejects protected tooling
  and policy paths. `non_goals` optionally names behavior/contracts that must stay unchanged, such
  as broad fallback catches, existing build config, public API names or lack of new global state.
  `case_ids` and `check_names` link existing evidence to rerun (empty if none); `where` is optional
  code location; `status` is `open|fixed|verified-fixed`. Every `FAIL`/`FLAKY` case must link to an
  open `fix` or `decision`; every failed/flaky check must link to an open `fix`, `decision` or
  `tooling`. Optional findings cannot own failures. Order executable findings by priority and
  dependencies; the plan groups decisions, tooling and optional items separately. Translate evidence
  into plain language — the generator rejects raw log/report/db/png/logcat/LeakCanary references in
  visible text.
- `checks`: human-readable rows `{name, result, details}`, including a mandatory `Last Arch` row
  whose details report new-entity and violation counts from `reports/last-arch.txt`. Another example:
  `"Автопроверки кода" / "PASS" / "Все тесты, анализаторы и проверки кода прошли без ошибок."`
  Do not paste log filenames, commands or raw dumps.
- `unverified` and `manual_steps`: honest plain-Russian list of what needs human/store action
  (real purchases, API 31, store console, etc.). Explain what to do, not which artifact to open.
- `verdict`: `BLOCKED` (any open Blocker/Critical, failing build/check, crash/data loss/security),
  `READY WITH RISKS` (only Major/Minor open and limitations listed), or `READY` (all changed
  scenarios verified, no open Major+). The presentation renders human labels ("Выпускать рано",
  "Можно выпускать с оговорками", "Можно выпускать").
- Changed behavior cases are already in `changes[].cases`; make sure every changed behavior has
  its scenarios and human results. Risk coverage is internal in `evidence.json`; no separate
  user-facing coverage matrix/report is required.

Before finalizing, ensure every executed case has a valid entry in `evidence.json`, all coverage
items are accounted for, findings follow the severity rules above and in `project-rules.md`, and
`git status --short` shows no new tracked/untracked files outside `build/release-audit/` (unless the
user asked for fixes/committed flows). The independent evidence gate runs after presentation
generation and browser verification in Step 6. Do not commit artifacts.

### 5. Store release notes — RU/EN, one text for both stores

Write a short user-facing "What's new" text for Google Play and RuStore from the final scope and
findings (this is a deliverable, not optional marketing copy):

1. Write plain-text files `$AUDIT_OUT/store-notes/ru.txt` and `$AUDIT_OUT/store-notes/en.txt`.
2. Rules:
   - Describe only **user-visible changes** from the release scope (new features, visible fixes,
     UX changes); skip internal refactors, dependency/build/test/Detekt/security notes and file
     paths. Never invent features that are not in the candidate build.
   - The same RU/EN pair is pasted into **both Google Play and RuStore** — no store-specific
     variants, no store names, no platform-specific wording.
   - Plain text only: no HTML, Markdown (`**`, `#`, `- `, links), URLs. Short sentences or `• `
     bullet lines are fine.
   - Match RU/EN structure: same number of non-empty lines and bullet lines.
   - Limit: **500 Unicode characters per language including spaces/newlines** (Google Play limit;
     RuStore allows more, so this pair fits both). Aim for 3–5 short bullets, <=500 chars.
   - If the release has no user-visible changes, use an honest generic line, e.g.
     `Улучшения стабильности и исправления ошибок.` / `Stability improvements and bug fixes.`
3. Validate and fix until it passes:
   ```bash
   python3 .agents/skills/release-audit/scripts/store_notes_check.py \
     --ru "$AUDIT_OUT/store-notes/ru.txt" --en "$AUDIT_OUT/store-notes/en.txt"
   ```
   It enforces the 500-char limit, plain-text/structure rules, no internal terms and no store
   names. Do not bypass failing checks.
4. Add the final text to `$AUDIT_OUT/presentation-data.json` as
   `"store_notes": {"ru": "<text>", "en": "<text>", "max_chars": 500}` — the presentation gets a
   copyable "Текст для магазинов" slide with both languages, so everything the developer needs is
   inside the presentation. The txt files are internal validation inputs; uploading/pasting into
   store consoles remains a manual step for the user.

### 6. Change-story presentation (default deliverable)

The user should be able to read the presentation and understand what changed and how the app
works now without reading the diff. Build it from the filled `$AUDIT_OUT/presentation-data.json`:

```bash
python3 .agents/skills/release-audit/scripts/build_presentation.py \
  "$AUDIT_OUT/presentation-data.json" \
  --screens-dir "$AUDIT_OUT/screens" \
  --evidence "$AUDIT_OUT/evidence.json" \
  --out "$AUDIT_OUT/presentation.html"
```

Requirements for the data (the generator validates them and fails on missing fields/files or raw
artifact references in visible text):
- Top-level: `app`, `version`, `commit`, `base`, `date`, `verdict`, `summary`,
  `changes`, `findings`, `checks`, `unverified`, `manual_steps`, and required `store_notes`
  (`{"ru": "...", "en": "...", "max_chars": 500}`; the same pair for Google Play and RuStore).
  `verdict` is `BLOCKED | READY WITH RISKS | READY`; findings use
  `Blocker/Critical/Major/Minor/Nit`. The generator rejects an unsafe verdict, invalid check result,
  duplicate case/finding ids and invalid store notes.
- Each change: unique `title`, `why` (why the developer/user notices it), `what_changed` (old → new),
  `how_it_works` (bullets describing current behavior), `technical` (code locations, shown as
  "Где в коде"), curated `screens` (objects with `file` + required human `caption`), and `cases`.
  `kind` is `feature|fix|improvement|behavior|refactor`.
- Each case: required stable unique `id`, `title`, `result` (`PASS|FAIL|UNVERIFIED|FLAKY`),
  `expected` ("Должно было"), `actual` ("Что произошло", human description), `steps`, `device`
  (human state description), `screenshots` with required human captions. No `evidence` field —
  evidence is internal.
- Findings: `severity`, `area`, `title`, `impact`, required `execution`
  (`fix|decision|tooling|optional`), `fix`, `test`, `case_ids`, `check_names`, optional `where` and
  `status`. Executable findings also require minimal `allowed_paths` and may include `non_goals`.
  Checks have human unique `name`, `result`, `details` and include `Last Arch`. All visible text is
  plain Russian; no logs/reports/DB/png/logcat/LeakCanary references.
- Internal evidence: `evidence.json` follows `assets/evidence.example.json`. Every non-UNVERIFIED
  case has existing run artifacts under `$AUDIT_OUT`; FLAKY also has `rerun_artifacts`. Stale case
  ids and evidence attached to UNVERIFIED cases are rejected. Coverage rows use
  `COVERED` + existing executed case ids or `N/A`/`UNVERIFIED` + reason; every change needs at least
  one row. Raw evidence stays out of visible presentation fields.
- Fix handoff: the generator writes `$AUDIT_OUT/fix-plan.md` with open `fix` findings in the supplied
  order, their allowed paths, non-goals, tests and linked reproduction details. Decisions, tooling
  and optional findings are listed in separate non-executable sections. Failed/flaky cases link to
  `fix`/`decision`; failed/flaky checks link to `fix`/`decision`/`tooling`, so a decision-only blocked
  audit honestly produces no executable tasks. The plan forbids out-of-scope edits, automatic fixes,
  store publishing and a follow-up audit.
- Screenshots are embedded into the HTML as base64, so `presentation.html` stays one portable file
  and works offline. No external requests/fonts/scripts.

Verify the generated file before finishing: the command prints slides/changes/cases/embedded
screenshot count and file size; if a browser is available open/serve the HTML and check the cover,
findings/action slides, one change overview, one cases slide, image lightbox, store-notes slide and
nav; otherwise at least confirm the file exists, is non-trivial size, contains `data:image/`
payloads, and say it was not visually opened. Never present it as verified if you did not open it.

Then run the independent evidence verifier brief from `references/subagent-briefs.md` on
`presentation-data.json` + `evidence.json` + generated `presentation.html` + `fix-plan.md` +
`reports/last-arch.txt`. It must check every visible claim against fresh internal evidence, challenge
implementation-derived UI expectations, repeat the Last Arch diff review, and verify severity,
coverage, cleanup, verdict and the fix handoff. Record SHA-256 of these five inputs with the verifier
result. If any data, evidence or generated file changes after verification, regenerate/reopen the
affected slides and rerun the verifier; the final accepted hashes must match the delivered files.
Never manually patch generated HTML or the plan: fix the data or generator and rebuild. Finish only
after this final gate and a clean `git status --short`.

The slide order is decision-first: cover, findings, unverified/manual actions, fix-plan handoff,
then change details, checks and store notes. The cover counts all cases as scenarios without calling
UNVERIFIED cases verified; each change also exposes its unverified count.

In the final chat reply: a short human summary — verdict in plain Russian, 2–4 key points (what
blocks or worries, what to do before publishing), and the clickable path to `presentation.html`.
Mention that the "План исправления" slide contains the command for a separate AI session and that
nothing will be fixed automatically. The store notes are inside it on the "Текст для магазинов"
slide with copy buttons. Do not send the developer to logs, reports, screens, DB or JSON for proof —
they are internal working files. Re-read the user's request and make sure every requested area was
actually checked.

### 7. If fixing is requested

Creating `fix-plan.md` is not a fix request. Start this section only after an explicit user command
to execute the plan or fix named findings. Otherwise leave the plan untouched for a separate session.
After the fixes, stop and let the user manually run the next full release audit.

Execute only open `fix` tasks within their `allowed_paths`; `decision`, `tooling` and `optional`
items require separate explicit commands. Reconfirm each defect against current code before editing.
If it is not reproducible, needs an unlisted path, or forces a policy/product decision, stop that
task and report the conflict instead of expanding scope.

Keep `.agents/**`, `build/release-audit/**`, `AGENTS.md`, `config/detekt/**` and
`detekt-rules-custom/**` read-only. Do not rename global APIs/files, restore deleted rules, change
manifest/build configuration, or alter public contracts unless the exact path and change are already
authorized by an executable task. Never bypass Detekt through baselines, suppressions or catch-variable
renames. Preserve broad fallback catches and existing failure behavior; do not add synchronization,
retries, delays, catch branches, public test helpers or parallel configuration sources for
hypothetical cases. Reuse existing sources of truth and choose the smallest direct correction.

Add each regression test within the allowed paths, run `./gradlew check` and the affected runtime
scenarios. Re-read the complete diff and finish with a Last Arch self-check: new entities with
numeric payload and concrete decisions, changed entities, removals/simplifications and verification
results. Leave old audit evidence and presentation untouched as history; the user manually runs the
next full release audit.
