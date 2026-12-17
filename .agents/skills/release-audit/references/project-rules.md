# Architecture and project-rules review

Use for the static architecture/rules track of `release-audit`. The project's `AGENTS.md` is
authoritative; this file turns it into review questions and evidence rules.

## Ground rules

- Read `AGENTS.md` in full and the changed diff before judging. Findings outside changed code are
  allowed only for release-wide risks (crash, security, data loss, broken build) and must be marked
  as pre-existing.
- Do not propose adding DI frameworks, layers/repositories/use-cases/mappers/data sources, a single
  ViewModel, model copies in UI, one-to-one mappers, or abstractions "for the future". These are
  prohibited by `AGENTS.md` and enforced partially by custom Detekt rules.
- Do not suggest refactors for style only. A finding must name a concrete, reachable failure or a
  current `AGENTS.md` rule violation. A theoretically possible race, provider failure, overflow or
  platform quirk without a reachable path is an assumption, not a defect to fix.
- Treat committed naming, Detekt configuration and deliberate deletions as project decisions. Do not
  re-enable disabled rules, restore historical rules/code, or rename global APIs just because another
  convention is possible. If the current choice is genuinely questionable, mark it `decision`; never
  turn it into an automatic repository-wide fix.
- Keep one finding about one defect or one policy. Do not bundle exception handling, naming and an
  unrelated Detekt rule into one task. Split them so each can be accepted, rejected or fixed alone.

## Automated gates and custom rules

Run `./gradlew check` and verify:
- Detekt warnings are errors (`failOnSeverity = Warning`); no baseline/suppression workarounds.
- Check the diff for newly added Detekt baseline/suppression entries, `@Suppress` additions,
  lint disables/baselines or removed checks; each needs a concrete justification, never used to
  hide a finding.
- Compose Detekt rules (`detekt-composeRules`) and ktlint wrapper are active.
- Android lint uses `warningsAsErrors = true`, `checkDependencies = true`.
- Custom rules in `detekt-rules-custom` encode project architecture:
  - `NoCleanArchitecture` — no repositories/use-cases/interactors/mappers/data sources/packages.
  - `NoCallProxy` — no function whose body only forwards to another entity.
  - `NoDefaultArguments` — pass behavior/dependencies explicitly.
  - `NoSingleUseAlias` — no local val that just renames a parameter and is used once.
  - `NoDeviceChecks` — adapt to window/`WindowSizeClass`, never device model/orientation/Build checks.
  - `NoContentDescription` — content descriptions are prohibited; controls must be labeled by visible text (standard icons get `null`).
  - `PreviewRequired` — public UI component files must contain a `@Preview`.
  - `NoComposableModifier` — no composable `Modifier` extension functions.
  - `NoResultAsErrorContract` — no `kotlin.Result`/`runCatching` as error contract.
  - `NamedSupertypeArguments`, `NoDefaultArguments` and ktlint naming/signature rules.
- Unit tests for changed logic exist and pass (`multiplatform/src/commonTest`, `androidHostTest`,
  `detekt-rules-custom/src/test`). Regression test required for every fixed bug per `AGENTS.md`.
  Map each changed logic file/behavior to its existing/new test; missing test is a Major finding.
  Test behavior through an existing suitable boundary: never make a symbol public or add a production
  helper solely to make an artificial test possible.
- Previews use `PreviewTheme`, fake data, no real DB/network/payments; normal and important states
  (empty/error/loading/locked/saving) are covered when UI changed.
- Localization parity: `composeResources/values` vs `values-ru`, `androidMain/res/values*`,
  `android-app/src/main/res/values*`; `LocalizationResourcesTest` covers compose resources keys,
  placeholders, plural categories. Platform-level text and iOS `ru.lproj` are checked manually.
- No foreign/unrelated changes; no secrets (`secrets.properties`, `local.properties`, `.env*`) read
  or committed; no debug logs/dead code left.

## Last Arch release gate

Run this as a separate, strict review after reading the complete diff. A green build and passing
runtime cases do not compensate for unnecessary architecture. Record a `Last Arch` row in `checks`;
its details include the numbers of new entities and confirmed violations. Every confirmed violation
is at least Major and belongs in `findings`, so a compliant diff cannot be hidden behind a READY
verdict or a Nit.

1. **Re-read the delivered diff.** Include new files, renames, tests, build/manifest changes and
   custom rules. Check that every change belongs to the release scope. Do not review a remembered or
   partial diff.
2. **Count every new entity's useful payload.** An entity is a class, interface, function, object,
   module or file. List concrete decisions inside it: conditions, branches, calculations,
   transformations, checks and effects. A call to another entity adds zero. Internally retain the
   entity name, code location, number and the decisions behind it for the evidence verifier.
3. **Inspect changed entities and connections.** Look for added global state, callbacks, interface
   methods, configuration sources, indirection, dependencies and behavior changes outside the defect.
   A mechanical rename across many files is a large behavioral-review surface even when tests pass.
4. **Choose the most direct solution.** For each new abstraction or extra branch, compare it with
   using the existing call, field, value or error boundary directly. Small duplication is cheaper
   than a proxy or framework. Ask what can be deleted or simplified; a replacement makes the old
   entity obsolete.
5. **Check the result as a reviewer, not as its author.** A number without the list of decisions is
   not evidence. The independent verifier repeats this review against the actual diff and rejects
   missing entity accounting.

Write `reports/last-arch.txt` with: reviewed diff scope; every new entity as
`name | file:line | payload N | concrete decisions`; changed entities and added connections;
removed/simplified entities; violation finding ids; final line `PASS`, `FAIL`, `UNVERIFIED` or
`FLAKY` matching the `Last Arch` check row. If there are no new entities, write that explicitly
instead of leaving the section empty.

Stop signals that require a finding or simplification before release:

- A new interface with one implementation and no second consumer; a proxy/forwarder with payload
  <= 1 unless frequent change or many dependents justify it; a one-to-one mapper/model copy; a new
  layer/package by habit; a wrapper without its own decisions; a repeated invariant check already
  guaranteed by a type or branch.
- A public helper introduced only for a test, an arbitrary limit, delay or timeout without a product
  or measured reason, and optimization without a measured problem.
- New synchronization, atomics, locks, retries, timers or wrap-around handling for a hypothetical
  event. Require a reachable reproduced failure and a regression test; otherwise do not prescribe
  the mechanism.
- A parallel source of truth or runtime metadata channel when an existing build/config value can be
  passed directly. New manifest metadata, global API/interface changes and repository-wide renames
  require a separately justified decision, not an incidental app fix.
- A change to Detekt that contests the committed policy, re-enables an intentionally disabled rule,
  restores deleted rules from history, or makes the current code pass through renamed catch
  variables, suppressions or baselines. Report a policy question as `decision` instead.
- Extra or duplicate `catch` branches and narrowed exception types that change existing failure
  behavior. Preserve broad `Exception` fallbacks at untrusted-input, backup/file-picker, date/time,
  platform, UI-action and receiver boundaries unless a proven contract and behavior test justify the
  change. Keep cancellation propagation where applicable. Never narrow a catch merely to satisfy
  `TooGenericExceptionCaught`, and never rename its parameter to `expectedException` to bypass it.

A Last Arch finding describes the unnecessary cost and the direct alternative; it does not authorize
an equally large cleanup. For pre-existing architecture outside the release scope, record context or
a `decision` rather than expanding the app-fix plan.

## Review lenses

### Entities and diff hygiene
- New entity payload: count decisions (conditions, branches, calculations, checks, effects; calling
  another entity does not count). A new entity with payload <= 1 is suspect unless frequently
  changing or used by many dependents. Wrappers with no own decisions should use the model directly.
- No copied data models into UI without new data/behavior; no redundant aliases, wrappers, mappers,
  layers, packages by habit; obsolete entities removed.
- Diff is minimal and focused; unrelated formatting/refactors are findings only if they add risk.
- State logic lives near usage (`remember*` state functions / scenario functions); business rules
  in pure functions with unit tests.

### UI architecture (Compose Multiplatform)
- Stateful screen vs stateless content: stateless content extracted; visibility determined by the
  caller; previews exist for content; domain components are not reused across domains or their
  contracts changed for a new feature.
- State ownership: single source of truth; `remember` keys correct; `LaunchedEffect` keys and
  cancellation; no duplicate derived state; `AsyncAction` / loading state prevents double actions.
- Effects: no duplicate side effects after recomposition/configuration change; `snapshotFlow`
  collection lifecycle; `DisposableEffect` cleanup; focus/keyboard/insets handled with
  `WindowInsets`, not hardcoded heights/device checks.
- `collectAsState` vs lifecycle-aware collection: check whether the project has
  `lifecycle-runtime-compose` available before demanding `collectAsStateWithLifecycle`; do not add a
  dependency without user approval. Flag only concrete leak/background-work risks.
- Theme: colors, typography, shapes, radii from `MaterialTheme`; dark-only `AppTheme`; no ad-hoc
  light theme; standard Material components; wrappers only with own logic.

### Navigation and state restoration
- Navigation3 `NavBackStack` with `RootRoute` serialization: pushing the same route guard, back
  stack behavior, predictive back, deep link routing when habit is missing or deleted, process
  restoration of saved state.
- Screen state after returning from details/editing/paywall: scroll position, selection, focus,
  top bar, draft preservation; no lost edits without confirmation.
- Dialogs/sheets: dismiss/back behavior, no orphaned states, no dismissing through destructive
  actions accidentally; `BackHandler` conflicts.

### Data and persistence
- Room schema/migrations (`multiplatform/schemas`, `Migration1To2`, `Migration2To3`): new schema
  version needs migration + test; verify upgrade with data from the previous released version.
- DAO use is direct per `AGENTS.md`; transactions for multi-step writes; ordering invariants
  (`HabitOrdering`), ids/converters, nullable/time conversions, timezone/clock changes.
- Backup/export/import (`BackupCodec`, `BackupTransfer`, `BackupCache`, `AndroidDataExporter`):
  validation, size limits, truncation, malformed/older/newer formats, duplicate ids, cache cleanup,
  FileProvider URI grants.
- Premium state/purchases: restore/entitlement lifecycle, flavor differences (`googleplay` vs
  `rustore`), unavailable store state, free-limit calculations, review prompt eligibility.
- Widgets (`HabitWidget`, widget provider/manager/pin receiver): data refresh after DB/premium
  changes, stale state, deep links.

### Async, concurrency, lifecycle
- Coroutine scopes tied to lifecycle/composition vs application scope; no leaked listeners/Activity
  references; `ReviewPrompter.attach/detach`, `AppUpdateHandler.attach/detach`,
  `PurchasePlatform.handlePayIntent`, widget receiver callbacks balanced.
- Main-thread work: DB/files/JSON/serialization/date calculations; `Dispatchers.IO` where needed;
  cancellation propagated (don't swallow `CancellationException`).
- Error handling explicit; no `Result`/`runCatching` contract; no silent catch without user-visible
  handling unless intentional; validation at boundaries (name length, time ranges, counts, comments).
- Global state: `AppInfrastructure` singletons and `lateinit` initialization order in
  `BreakBadHabitsApp`; `Ticks` global ticker; `AppTimeZone` captured at startup — check behavior
  after timezone/time changes; `HttpClient`/remote config failures cannot crash startup.

### Common/platform boundaries
- `expect/actual` declarations in `commonMain`/`androidMain`/`iosMain` match; trailing signature
  changes in common require iOS actual updates even when an iOS build is not run.
- Android-specific code in `android-app`, platform abstractions in `multiplatform/src/androidMain`:
  no Android APIs leaking into `commonMain`; no iOS-only assumptions in shared UI.
- Shared-code changes that affect AppPlatform.Ios branches must be flagged for iOS verification.

### Verification expectations
- Attach `file:line` to every finding and name the violated rule or concrete failure mode.
- New pure logic without a unit test is a Major finding (regression risk); changed DB/migration
  without migration test is Critical.
- Distinguish "confirmed by runtime" from "static risk"; runtime track must confirm observable
  issues.
