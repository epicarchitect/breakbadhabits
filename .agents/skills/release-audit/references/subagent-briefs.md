# Subagent briefs (static tracks + evidence verifier)

Use when delegating `release-audit` static tracks to subagents (allowed by repository `AGENTS.md`).
Main thread keeps runtime testing, fixes, and final verdict. Each subagent is read-only: no edits,
no git mutations, no reading/printing secrets (`secrets.properties`, `local.properties`, `.env*`,
keystores). Give each the audit scope explicitly: base ref, changed files, `AUDIT_OUT`, and the
current `git status --short` (so it does not touch foreign changes).

## Common output contract (paste into every brief)

```text
Return ONLY this structure in your final message (no code edits, no generic advice):
1. Scope read: changed files/areas you actually inspected.
2. Findings (ordered by severity). For each:
   - Severity: Blocker/Critical/Major/Minor/Nit (definitions from SKILL.md)
   - Area + file:line (or command output path)
   - Evidence: exact snippet/output proving it (not assumptions)
   - Why it fails: concrete failure/rule violation
   - Fix direction + regression test to add
3. Needs runtime confirmation: observable behaviors/edge cases the main agent must test on emulator.
4. Not checked / assumptions.
Rules: no edits, no git commands that change state, never print secret values, if the diff is empty
or base is unclear report that instead of inventing scope.
```

## Brief 1 — Architecture and project rules

```text
You are reviewing repository <repo> for the release-audit architecture/rules track.
Read <repo>/AGENTS.md, <repo>/.agents/skills/release-audit/SKILL.md, and
<repo>/.agents/skills/release-audit/references/project-rules.md first.
Scope: files from scripts/release_scope.py — boundary (last versionCode raise)..HEAD + working
tree app changes (list: <changed files summary>).
Review every changed file plus affected call sites/dependents. Focus:
- entity payload/AGENTS.md prohibited layers/DI/ViewModel/mappers/copies/single-use aliases;
- custom Detekt rules and suppressions (no new baseline/suppression hiding warnings);
- state ownership, Compose effects, navigation3/back stack, DB schema/migrations/DAO,
  async/coroutine/error handling, watch out for attach/detach and app-scope lifetimes;
- commonMain/expect-actual/iOS static impact;
- unit tests for changed logic (name missing test cases), previews/fake data, EN/RU parity.
Run read-only checks if useful (./gradlew check output may be provided by main thread; do not edit).
<COMMON OUTPUT CONTRACT>
```

## Brief 2 — Security and privacy

```text
You are reviewing repository <repo> for the release-audit security/privacy track.
Read <repo>/AGENTS.md, <repo>/.agents/skills/release-audit/SKILL.md, and
<repo>/.agents/skills/release-audit/references/security.md first.
Scope: <changed files summary> + release context (flavors googleplay/rustore, APK path if built).
Review static security surface: merged manifest/components (both flavors), exported components
and intent/deep-link validation, PendingIntent flags, FileProvider/file_paths, backup/data rules,
export/import backup validation, permissions actually used (check POST_NOTIFICATIONS etc.),
network/HTTPS/Ktor/logging, analytics/privacy, payments (Play/RuStore), debug-only code removal,
R8/ProGuard risks. Use read-only commands (aapt2/apkanalyzer/git grep -l) but never print secret
values or open secret files. Run <repo>/.agents/skills/release-audit/scripts/artifact_audit.py
on the release APK if present.
<COMMON OUTPUT CONTRACT>
```

## Brief 3 — UI/UX static audit

```text
You are reviewing repository <repo> for the release-audit UI/UX static track.
Read <repo>/AGENTS.md, <repo>/.agents/skills/release-audit/SKILL.md,
<repo>/.agents/skills/release-audit/references/ui-ux.md, and
<repo>/.agents/skills/design/references/mobile-checklist.md first.
Scope: changed UI files/resources (<changed files summary>) plus their previews/strings.
Do not do runtime screenshots (main thread handles emulator). Find static risks:
hardcoded colors/typography/shapes/spacing, fixed sizes/clipping at fontScale 2.0 and RU text,
touch targets <48dp, icon-only controls without visible text (NoContentDescription is a project
rule; TalkBack is not supported), missing loading/empty/error/disabled/premium states, keyboard/
inset/scroll/adaptive/layout issues, copy/grammar/units/EN-RU parity, paywall transparency,
missing previews for changed UI. Check exact boundary values from code when relevant (name max 30,
comment max 1000, free habit limit 3). List which items need a screenshot confirmation.
<COMMON OUTPUT CONTRACT>
```

## Brief 4 — Memory and performance static audit

```text
You are reviewing repository <repo> for the release-audit memory/performance track.
Read <repo>/AGENTS.md, <repo>/.agents/skills/release-audit/SKILL.md,
<repo>/.agents/skills/release-audit/references/performance-memory.md and
<repo>/.agents/skills/jetpack-compose-performance/SKILL.md first.
Scope: <changed files summary> plus call sites and lifecycle owners.
Find leak/lifetime risks (singletons/context, listeners attach/detach, coroutine scopes,
LaunchedEffect/DisposableEffect/collectAsState, global Ticks, DB/file/stream handles),
main-thread work (DB/JSON/file/date/sorting in composition or callbacks), Compose
recomposition/layout risks per the performance skill (do not propose @Immutable on collections
or ImmutableList replacements), startup risks, missing cancellation/error propagation.
List concrete runtime checks (LeakCanary loops, meminfo, crash/ANR, gfxinfo, startup).
<COMMON OUTPUT CONTRACT>
```

## Brief 5 — Evidence verifier (presentation check)

```text
You are the independent verifier for a release-audit presentation at <repo>/build/release-audit/<run>/
(presentation-data.json + evidence.json + presentation.html + fix-plan.md) against the internal
evidence in that same folder. Read <repo>/AGENTS.md and
<repo>/.agents/skills/release-audit/SKILL.md. Do not edit.
Verify:
- every executed case id has an evidence.json entry; referenced artifacts exist, belong to this run
  and support its exact result; FLAKY contains both attempts; stale evidence entries are rejected;
- every visible claim in presentation-data.json / presentation.html matches fresh internal evidence
  (file:line still matches, command output/log/screenshot is from this run, screenshot + caption
  show the claimed defect/result);
- presentation text is human-readable Russian for the sole developer: no logs/, reports/, .db,
  .png, logcat, LeakCanary, raw commands or "evidence" dumps in visible fields; screenshots all
  have human captions; findings have plain-language impact + fix (and optional code where);
  checks/details are human, not log dumps;
- severity follows SKILL.md and project-rules.md (including Major for missing tests of changed
  logic); every changed behavior has at least one scenario/result; every PASS has evidence;
  coverage dimensions are COVERED with case ids or N/A/UNVERIFIED with concrete reasons;
  UNVERIFIED and manual steps are honest; the verdict (BLOCKED/READY WITH RISKS/READY) is supported;
- fix-plan.md contains every open finding exactly once in the supplied execution/dependency order,
  excludes fixed findings, includes concrete regression tests and valid linked cases/checks with
  reproduction details, covers every failed/flaky result, and prohibits automatic fixes and an
  automatic follow-up audit; the presentation command points to this exact plan;
- device settings restored and proven by the saved post-reset status, no outside-build artifacts or
  unintended git changes.
Return: confirmed claims, rejected/downgraded claims with reasons, human-readability violations,
missing coverage, and whether the verdict is supported. Include SHA-256 of presentation-data.json,
evidence.json, presentation.html and fix-plan.md so the main agent can prove that no files changed
after review.
```
