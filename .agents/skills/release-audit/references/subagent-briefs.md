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
   - Why it fails: concrete reachable failure or current project-rule violation (not a hypothetical
     best practice); one finding covers one defect/policy
   - Execution: fix / decision / tooling / optional; for fix, the smallest allowed_paths and non-goals
   - Fix direction + regression test through an existing suitable boundary
3. Needs runtime confirmation: observable behaviors/edge cases the main agent must test on emulator.
4. Not checked / assumptions.
Rules: no edits, no git commands that change state, never print secret values, if the diff is empty
or base is unclear report that instead of inventing scope. Do not recommend repository-wide renames,
restoring deleted rules, narrowing fallback catches or changing audit tooling as incidental fixes.
```

## Brief 1 — Last Arch review

```text
You are the independent Last Arch reviewer for repository <repo>.
Read <repo>/AGENTS.md and <repo>/.agents/skills/lastarch-review/SKILL.md first.
Scope: <exact base ref, commits and changed files including working-tree changes>.
Review the actual complete diff and affected dependents. Follow the skill's entity-payload,
changed-connection, direct-alternative and simplification rules. Return the skill's exact report
structure with stable LA finding ids and a final status line. The main agent will persist the report
to $AUDIT_OUT/reports/last-arch.txt and map violations to findings. Do not edit files, do not review
a remembered diff, and do not duplicate the broader architecture track.
```

## Brief 2 — Architecture and project rules

```text
You are reviewing repository <repo> for the release-audit architecture/rules track.
Read <repo>/AGENTS.md, <repo>/.agents/skills/release-audit/SKILL.md, and
<repo>/.agents/skills/release-audit/references/project-rules.md first.
Scope: files from .agents/skills/release-notes/scripts/release_scope.py — boundary (last versionCode
raise)..HEAD + working tree app changes (list: <changed files summary>).
Review every changed file plus affected call sites/dependents. Focus:
- AGENTS.md prohibited layers/DI/ViewModel/mappers/copies/single-use aliases;
- custom Detekt rules and suppressions (no new baseline/suppression hiding warnings, no contesting
  committed naming/rule policy and no catch-variable renames to bypass a rule);
- state ownership, Compose effects, navigation3/back stack, DB schema/migrations/DAO,
  async/coroutine/error handling, watch out for attach/detach and app-scope lifetimes;
- commonMain/expect-actual/iOS static impact;
- unit tests for changed logic (name missing test cases), previews/fake data, EN/RU parity.
Last Arch is a separate track; do not repeat its entity ledger here.
Run read-only checks if useful (./gradlew check output may be provided by main thread; do not edit).
<COMMON OUTPUT CONTRACT>
```

## Brief 3 — Security and privacy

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

## Brief 4 — UI/UX static audit

```text
You are reviewing repository <repo> for the release-audit UI/UX static track.
Read <repo>/AGENTS.md, <repo>/.agents/skills/release-audit/SKILL.md,
<repo>/.agents/skills/release-audit/references/ui-ux.md, and
<repo>/.agents/skills/design/references/mobile-checklist.md first.
Scope: changed UI files/resources (<changed files summary>) plus their previews/strings.
Do not do runtime screenshots (main thread handles emulator). Build the mandatory whole-screen
state × element matrix from ui-ux.md, including unchanged sibling offers and their visibility
predicates. Challenge whether each conditional banner/offer/CTA belongs in each state; never treat
the new implementation as proof of expected behavior. Explicitly compare zero-event and populated
habit details when that screen is affected: a lone widget/promotional offer while sibling offers are
suppressed is a defect by default without explicit product evidence. Do not reduce this question to
scroll/clipping geometry. Then find static risks:
hardcoded colors/typography/shapes/spacing, fixed sizes/clipping at fontScale 2.0 and RU text,
touch targets <48dp, icon-only controls without visible text (NoContentDescription is a project
rule; TalkBack is not supported), missing loading/empty/error/disabled/premium states, keyboard/
inset/scroll/adaptive/layout issues, copy/grammar/units/EN-RU parity, paywall transparency,
missing previews for changed UI. Check exact boundary values from code when relevant (name max 30,
comment max 1000, free habit limit 3). List state-contrast cases and expected absences that need
screenshot/UI-tree confirmation.
<COMMON OUTPUT CONTRACT>
```

## Brief 5 — Memory and performance static audit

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

## Brief 6 — Evidence verifier (presentation check)

```text
You are the independent verifier for a release-audit presentation at <repo>/build/release-audit/<run>/
(presentation-data.json + evidence.json + presentation.html + fix-plan.md + reports/last-arch.txt)
against the internal evidence in that same folder. Read <repo>/AGENTS.md,
<repo>/.agents/skills/release-audit/SKILL.md and
<repo>/.agents/skills/lastarch-review/SKILL.md. Do not edit.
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
- expected behavior comes from user goals/product rules, not from restating the implementation;
  changed conditional UI has a whole-screen state × element matrix, including unchanged sibling
  offers and expected absences; zero-event habit details is compared with populated details when
  relevant; PASS is rejected if product intent is merely assumed; layout fixes do not hide an
  unanswered question about whether an element belongs in the state;
- severity follows SKILL.md, project-rules.md and lastarch-review/SKILL.md (including Major for
  missing tests and every confirmed Last Arch violation); reports/last-arch.txt is non-empty and
  accounts for every new entity with numeric payload and concrete decisions against the actual
  complete diff; its final status matches the check row, the row has non-empty counts and READY is
  impossible unless it is PASS; repeat that review independently using lastarch-review;
  every changed behavior has at least one scenario/result; every PASS has evidence;
  coverage dimensions are COVERED with case ids or N/A/UNVERIFIED with concrete reasons;
  UNVERIFIED and manual steps are honest; the verdict (BLOCKED/READY WITH RISKS/READY) is supported;
- fix-plan.md contains every open fix finding exactly once in the supplied execution/dependency
  order, excludes fixed findings, and routes decision/tooling/optional findings to non-executable
  sections; executable tasks have minimal allowed_paths, useful non-goals, concrete regression tests
  and valid linked cases/checks; failed/flaky cases link to open fix/decision findings and checks to
  open fix/decision/tooling findings without making those findings executable; the plan
  prohibits out-of-scope edits, tooling/policy changes, automatic fixes and an automatic follow-up
  audit; the presentation command points to this exact plan;
- device settings restored and proven by the saved post-reset status, no outside-build artifacts or
  unintended git changes.
Return: confirmed claims, rejected/downgraded claims with reasons, human-readability violations,
missing coverage, Last Arch result, and whether the verdict is supported. Include SHA-256 of
presentation-data.json, evidence.json, presentation.html, fix-plan.md and reports/last-arch.txt so
the main agent can prove that no files changed after review.
```
