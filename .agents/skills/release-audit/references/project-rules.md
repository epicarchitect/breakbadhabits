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

## Last Arch

Run `.agents/skills/lastarch-review/SKILL.md` as the separate strict diff review. Keep its entity
ledger and simplification findings there; this reference covers the broader architecture review.

## Review lenses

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
