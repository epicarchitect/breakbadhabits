---
name: android-emulator-qa
description: >-
  Runtime QA specialist for Break Bad Habits on Android emulator/device via adb and Maestro. Use
  whenever the user asks to run, reproduce, verify or screenshot any Break Bad Habits Android
  scenario on an emulator or connected device, write or run Maestro/adb flows, dump the UI
  hierarchy, audit touch targets/labels, or check font scale, locale (EN/RU), rotation, keyboard/IME,
  process death, offline/network, tablet/fold/narrow layout, navigation modes, startup time,
  crashes/ANR/LeakCanary/logcat, or other runtime behavior. Also triggers on "прогони на эмуляторе",
  "проверь на устройстве", "воспроизведи баг на эмуляторе", "сделай скриншот экрана", "проверь
  шрифт/локаль/поворот/клавиатуру", "Maestro", "adb", "UI-дамп реального запуска". Invoked by
  release-audit as its runtime track; this skill executes only runtime scenarios, not a full release
  audit (architecture, static UI/security/performance review, store notes, presentation or fix
  plan). Run it even for a single requested scenario.
---

# Android Emulator QA

Execute requested Break Bad Habits runtime scenarios on an Android emulator or connected device and
return fresh evidence per case. For any scenario, read
`references/runtime-emulator.md` first — it owns the device helper commands, Maestro flow
conventions, project limits, risk-based edge dimensions, failure/flake protocol, cleanup contract
and per-case output fields.

## Guardrails

- Read `AGENTS.md`, `git status --short` and `git diff` first. Do not touch foreign changes or
  overwrite existing artifacts from other runs.
- Do not edit app code, tests, skills, tooling, `AGENTS.md` or Detekt config. Report defects; do not
  fix them in this skill.
- No git-mutating commands. Never read or print `secrets.properties`, `local.properties`, `.env*` or
  keystores. Use synthetic data only; never confirm real purchases or store uploads.
- Use only `emulator-*` devices by default: `device.sh` never auto-selects a connected phone, and
  `boot` refuses non-emulator `ANDROID_SERIAL`. Keep window/transition/animator scales at `1` so
  motion and navigation transitions are verified with real animation timing.
- Never fake a visual, runtime, manual, account/store or API 31 check. The provided Premium mock is
  a real app-side runtime check with an explicit test double: execute it for premium behavior, label
  it as a test store, and never present it as an actual store/account transaction. Inspect screenshots
  with `ReadMediaFile` before claiming visual results; otherwise record `UNVERIFIED` with the reason
  and manual step.

## Artifacts and device setup

- Artifacts live under `$AUDIT_OUT` (default `build/android-emulator-qa/current`), in `screens/`,
  `ui/`, `logs/`, `reports/`, `flows/` (plus `db/` and `maestro/` when used). Never commit them.
- `release-audit` overrides `AUDIT_OUT=build/release-audit/<run-id>`; honor that value and consume
  the supplied scope/scenario plan. For standalone runs, derive only the scenarios the user
  requested.
- Bash calls use fresh shells: pass `AUDIT_OUT=...` explicitly or export it with
  `DEV=.agents/skills/android-emulator-qa/scripts/device.sh` in one shell group.
- Setup: `"$DEV" doctor`, `"$DEV" boot [AVD]`, `"$DEV" install [googleplay|rustore|apk]`,
  `"$DEV" reset`, then run the scenario. Follow `references/runtime-emulator.md` for Maestro flows,
  toggles (`font`, `locale`, `rotate`, `nav`, `network`, `resize`, `ime`), project boundaries and the
  mandatory `scripts/premium_mock.py` workflow for active Premium/purchase scenarios.

## Execution and evidence

- Clear logcat (`logs-clear`) before each scenario group; use only artifacts created in this run.
- Assert before acting in Maestro flows (`maestro check-syntax` first); prefer visible text and
  UI-tree-derived points. Copy `assets/flows/create-habit.yaml` into `$AUDIT_OUT/flows/` — never
  run the asset in place.
- On failure capture screenshot + `ui` + `logs`, mark `FAIL`, reset state and rerun once from clean
  state: pass on rerun → `FLAKY` with both evidence sets; fail again → `FAIL`. Never retry silently
  until green. Any crash/ANR reached through normal supported usage is a Blocker; hand-crafted or
  lab-only inputs the app cannot produce follow the release relevance filter in
  `release-audit/SKILL.md`.
- Restore device state (`font 1.0`, `locale reset`, `rotate reset`, `network online`,
  `resize reset`), save `"$DEV" status | tee "$AUDIT_OUT/reports/status-after-reset.txt"`, then
  `"$DEV" stop`.

## Output

Emit one record per requested case using the per-case output contract in
`references/runtime-emulator.md`: stable `id`, `title`, `steps`, `expected`, `actual`,
`device_state` in human words, `result` (`PASS`/`FAIL`/`FLAKY`/`UNVERIFIED`), this-run relative
`artifacts`, and `commands`.

- Standalone: present these records as the final summary with artifact paths and commands; do not
  write presentation files.
- Invoked by `release-audit`: return the same records for the caller to transfer into
  `presentation-data.json` and `evidence.json`; do not create a separate results file.

Helper tests: `python3 -m unittest discover -s .agents/skills/android-emulator-qa/tests -v`.
