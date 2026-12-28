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
- Prove claims before writing findings: check every production call site and every platform
  implementation of an interface. "Ignored", "unused", "duplicate", "impossible" needs named
  checked sites; a simplification must preserve observable behavior, ordering, waiting/suspend
  timing, cancellation and platform parity. An unproven candidate is a question or `UNVERIFIED`,
  not a finding.
- Treat current naming, Detekt configuration, custom rules and deliberate deletions as fixed project
  decisions. Never propose changing, restoring, enabling, disabling or rewording rules and never open
  a `decision` about them. Review only whether the current checks pass and whether production behavior
  has a concrete defect.
- Nearby source/resource comments that explicitly state intentional product behavior are product
  evidence. Accept matching behavior as expected; do not reopen the product decision without a
  concrete contradiction of that intent.
- Keep one finding about one production defect. Do not bundle exception handling, naming and an
  unrelated Detekt rule into one task.

## Automated gates and custom rules

Run `./gradlew check` and verify:
- Detekt warnings are errors (`failOnSeverity = Warning`); the current rules are accepted as-is.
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
- Existing tests run as part of `./gradlew check`. Do not map changed files to expected tests, report
  missing coverage, request new test infrastructure or extract production functions just to test UI
  wiring. Regression tests belong only to the separate fix flow for a confirmed defect.
- IDE `@Preview` functions, `PreviewTheme`, preview fixtures and preview-only architecture are
  excluded from release findings and the release Last Arch ledger. This exclusion does not include
  the user-facing Android widget-picker preview resources.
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
  caller; domain components are not reused across domains or their contracts changed for a new feature.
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
  version needs a migration and an upgrade-with-data runtime verification from the previous release.
- DAO use is direct per `AGENTS.md`; transactions for multi-step writes; ordering invariants
  (`HabitOrdering`), ids/converters, nullable/time conversions, timezone/clock changes.
- Backup/export/import (`BackupCodec`, `BackupTransfer`, `BackupCache`, `AndroidDataExporter`):
  validation, size limits, truncation, malformed/older/newer formats, duplicate ids, cache cleanup,
  FileProvider URI grants.
- Premium state/purchases: restore/entitlement lifecycle, flavor differences (`googleplay` vs
  `rustore`), unavailable store state, review prompt eligibility.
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
- Attach `file:line` to every internal finding and name the concrete failure mode.
- Distinguish "confirmed by runtime" from "static risk"; runtime track must confirm observable
  issues. Do not report missing tests or preview variants as verification findings.
