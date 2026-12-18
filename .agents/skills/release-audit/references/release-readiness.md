# Release and store readiness

Use for `release-audit` step 3. Every item needs command output or artifact evidence; unavailable
manual/store steps are marked UNVERIFIED, not assumed.

## Build and automated gates

- `./gradlew check` passes (Detekt warnings-as-errors incl. custom rules, unit tests, lint for
  `googleplayDebug` and `rustoreDebug`). Save failure output if red; do not suppress findings.
- Build all affected variants:
  - `./gradlew :android-app:assembleGoogleplayDebug :android-app:assembleRustoreDebug`
  - `./gradlew :android-app:assembleGoogleplayRelease :android-app:assembleRustoreRelease`
    (release signing uses `secrets.properties`; never print its values; if signing config is
    missing/fails, report the exact failure and mark release artifact checks UNVERIFIED).
  - `bundleGoogleplayRelease` / `bundleRustoreRelease` if Play upload bundle is the deliverable
    (inspect `android-app/build/outputs/bundle/<flavor>Release/*.aab`).
- Lint reports: check `android-app/build/reports/` and variant lint tasks; `warningsAsErrors=true`.
  Current Detekt/lint configuration and deliberate rule changes are accepted project policy; do not
  create findings or decisions about restoring, enabling, disabling or rewording rules.
- Verify release artifact properties with the deterministic helper and save its output:
  ```bash
  python3 .agents/skills/release-audit/scripts/artifact_audit.py \
    android-app/build/outputs/apk/googleplay/release/breakbadhabits-*-googleplay-release.apk
  python3 .agents/skills/release-audit/scripts/artifact_audit.py \
    android-app/build/outputs/apk/rustore/release/breakbadhabits-*-rustore-release.apk
  ```
  It prints size, SHA-256, package/versionCode/versionName, min/target SDK, manifest flags
  (`debuggable`, `allowBackup`, backup/data rules, cleartext, localeConfig), all permissions,
  exported components (app vs SDK), app-owned exported mismatch warnings, mapping/native symbols,
  and `WARNINGS`. Required invariants include release not debuggable and `allowBackup=false`.
  Compare app-owned exported components and per-flavor permissions/intent filters with the current
  source manifests and intended platform contracts; review SDK components separately. The helper's
  built-in expected exported set is a snapshot, not an immutable product policy. If an intentional
  app change makes the helper or this reference stale, record a `tooling` finding for a separate
  task; never edit the skill during an app-fix session and never reshape the app just to match the
  stale snapshot. For AAB: use `bundletool dump manifest --bundle <app.aab>` if available; with no
  local bundletool mark AAB manifest inspection UNVERIFIED (APK audit does not cover AAB).
- Debug artifacts are not release deliverable: `assemble*Debug` only for emulator QA; check no
  debug build is staged/uploaded accidentally.
- Versioning: `.agents/skills/release-notes/scripts/release_scope.py` puts the boundary at the last
  commit that raised `versionCode`
  (normally the previous release commit). If current `versionCode`/`versionName` still equal that
  boundary value, this is expected for a pending release candidate: record "bump
  `versionCode`/`versionName`, rebuild APK/AAB and re-run artifact audit" as a manual pre-release
  step (and in `manual_steps` of the presentation), NOT as a Blocker finding by itself. Report
  Blocker/Critical only if the user says the artifacts are ready for store upload, an upload was
  attempted, or an explicit bump duplicates an already published store version. When the version
  already differs from the boundary, verify it is greater than the boundary value.
  `archivesName` uses versionName automatically. DB schema version change requires a migration and
  upgrade-with-data verification.
- Missing tests, screenshot-test infrastructure and other coverage gaps are not release findings.

## Release artifact smoke and R8

- R8/minify/shrink enabled for release in `android-app/build.gradle.kts`; ProGuard files listed.
  Run the `r8-analyzer` skill on `android-app/build/outputs/mapping/<flavor>Release/` (mapping.txt,
  configuration.txt, seeds.txt, usage.txt) and `proguard-rules.pro`; check for missing/over-broad
  rules, reflection failures, removed classes needed by serialization/Room/Compose/resources.
  Mapping files exist for both release flavors (artifact_audit prints existence + SHA-256 of APK).
- Install release APK on a fresh emulator through `android-emulator-qa`
  (`DEV=.agents/skills/android-emulator-qa/scripts/device.sh`, then `"$DEV" install
  <path-to-release-apk>`; clear data),
  run the changed key flows + core smoke (dashboard, create habit, details, event record, settings,
  paywall open/close, deep link) on both flavors where signing/build exists. Check:
  - no R8/ClassNotFoundException/NoSuchMethodError crash; logcat clean;
  - no debug tools/LeakCanary/logging; no sensitive log output;
  - widget/deep link/import-export still work under R8 (serialization `@Serializable` routes,
    Room generated code, enums, reflection).
- Check release vs debug manifest/resource differences: debug-only permissions/components absent;
  `allowBackup=false`, data extraction rules, exported components identical intended set.
- API level coverage: release supports `minSdk=31`, but local AVDs are API 36/37. Verify lint has
  no NewApi issues and test on an API 31 device/AVD if available; otherwise mark API 31 UNVERIFIED
  and recommend Play pre-launch report / physical device coverage.
- Dependency/size sanity: compare release APK/AAB size vs previous release if available; verify
  new dependencies are declared in `gradle/libs.versions.toml` (no ad-hoc versions), no unwanted
  SDKs/permissions from merged manifest (`sdkDependencies.txt` artifacts if present). No CVE
  scanner is configured in this repo — do not claim a vulnerability scan; state it as UNVERIFIED
  if relevant.
- Baseline profiles: check whether the project has configuration; if absent, record only the limit
  of the performance evidence. Do not propose test infrastructure or coverage work.

## Store/privacy/content readiness

- Permissions: every manifest permission is justified and used by code/sdk, and matches Play Data
  Safety/RuStore declaration. Verify the actual current manifest and code rather than relying on the
  skill's snapshot (which included `INTERNET`, `ACCESS_NETWORK_STATE` and `POST_NOTIFICATIONS`). An
  unused permission needs evidence and a minimal removal decision; never add a notification feature
  merely to justify an existing permission. Review SDK-merged permissions per flavor.
- Privacy/data safety: analytics (AppMetrica) disclosed; local habit/event data, export/import,
  widgets, purchase processing, no accounts; privacy policy link in Settings opens a valid page;
  Data Safety answers match actual collection/sharing. Check no ads/IDFA-like collection added
  without declaration.
- Paywall/billing compliance: clear price/period/trial/renewal/restore/close; Google Play Billing
  via Play SDK; RuStore Pay via RuStore SDK; no external payment links violating store policy;
  both flavors show the correct store flow. Use `android-emulator-qa/scripts/premium_mock.py` for
  active Premium, purchase success/cancel/pending/failure and restore through the real UI. Real store
  SDK/server transactions remain manual/unverified without store accounts; mocked app-side premium
  flows do not.
- Target API: targetSdk/compileSdk 37; confirm current Play target API deadline requirement (check
  official Play policy at audit time if relevant) and edge-to-edge/behavior changes tested.
- Store listing: inspect `store-listing/en` and `store-listing/ru` for text/screenshot parity,
  no mention of removed features/stale prices, no other-store mentions ("Google Play"/"App Store"
  copy traps), feature graphic/icon/screenshots match current UI (widget changes etc.), RU/EN
  descriptions complete. Screenshots for store may require manual capture — list as UNVERIFIED if
  not produced.
- Store release notes: invoke `.agents/skills/release-notes/SKILL.md` with the detected scope and
  `AUDIT_OUT`. It owns the RU/EN pair, `store-notes/ru.txt`/`en.txt` and validation. Include the
  validated pair in `presentation-data.json` (`store_notes`) so it is copyable from the presentation
  slide, and keep "paste the same RU/EN text into both consoles" in manual steps. Actual store
  console entry remains UNVERIFIED.
- Localization: `LocalizationResourcesTest` passes; `android-app/src/main/res/values*`,
  `multiplatform/src/androidMain/res/values*`, `composeResources/values*` parity; `locales_config`
  en/ru; widget strings in both languages; platform-level strings (app name, widget name/description)
  translated.
- Widget: metadata XML (`minWidth/minHeight/resizeMode/updatePeriodMillis/previewLayout/previewImage`),
  label, config activity/exported receiver, preview layout in both locales; widget update after
  data/premium changes; widget deep link to habit config; sizing on tablet/fold. Read metadata/layout
  comments before judging: deliberate picker clipping or sizing documented there is accepted product
  intent when the implementation matches.
- Review/update flows: Play In-App Review/Update and RuStore equivalents cannot be fully tested
  without store; verify reachable eligibility behavior statically or through runtime cases and mark
  the real prompt launch UNVERIFIED. Do not report missing tests. `AppUpdateHandler` render/attach
  paths are smoke-tested on emulator; no crash when Play/RuStore absent.
- Deep links/deeplink extra: verify shipping activity intent filters and extras; widget pending
  intents; no exported test components.
- iOS/no-build note: no standalone iOS build unless user asks; shared-code changes (commonMain /
  expect-actual / Compose resources) must be flagged for an iOS verification pass before iOS
  release. Do not claim iOS verified from Android evidence.

## Rollout and post-release readiness

Prepare these before upload (record the plan in the presentation; store actions remain manual/UNVERIFIED):
- **Mapping and symbols**: preserve `mapping.txt` and `native-debug-symbols.zip` for the exact
  uploaded build (upload mapping to Play, keep for RuStore/hotfix crash deobfuscation); never
  overwrite mapping from a different build.
- **Staged rollout**: define track order (internal/closed → production %, e.g. small % then
  expand) and promotion criteria before release. Decide who watches crash/ANR/vitals after publish.
- **Halt/rollback plan**: define thresholds before rollout (e.g. crash/ANR above baseline or
  Android Vitals bad-behavior threshold, store rejection, payment regression); on breach halt
  rollout and ship a hotfix (installed apps cannot be downgraded; `versionCode` must increase,
  DB migrations must remain forward-compatible). Verify rollback/hotfix path and that previous
  release artifacts/mapping are retained.
- **Post-release verification**: after store publish, install the store build on a clean device,
  smoke the changed flows + widget/deep link/purchase restore, watch crash/ANR/Android Vitals and
  AppMetrica events, verify store listing and privacy forms published correctly, monitor reviews
  for regressions. If analytics crash reporting is used, confirm events arrive.

## Manual-only checklist (report as UNVERIFIED unless user confirms)

- Play Console / RuStore Console: upload AAB/APK, paste the same validated RU/EN `store-notes`
  into both "What's new" fields, Data Safety form, content rating, pricing, subscriptions
  products, release tracks/staged rollout plan, signing upload key, store listing review, Play
  pre-launch report / Android Vitals review.
- Real purchase/restore in store sandbox (license testers), review/update prompts with store
  account, background store update behavior. This manual item covers actual store SDK/server
  integration after the mandatory mocked app-side purchase and entitlement scenarios.
- Physical device checks not simulatable headlessly: API 31 device, fold hinge posture, real
  cutout, real keyboard/IME behavior, real performance/jank/baseline profile, thermal/network
  conditions, widget launcher pinning on MIUI, backup/transfer Android-to-Android. (TalkBack is
  not supported by project rule and is not verified.)
- Upgrade from previous published APK if that APK/signing key is not available locally.
- AAB manifest inspection if bundletool is unavailable; iOS build if shared code changed and
  user asks for an iOS verification pass.

## Internal evidence to gather

Keep these for your own verification — do not paste paths/logs into presentation-visible text;
translate outcomes into human `checks`/findings/summary:
commands + outputs for check/builds, `artifact_audit.py` output (with APK SHA-256, permissions,
exported components, warnings) for both release flavors, mapping/R8 findings, release smoke
logs/screenshots, manifest/permission diff per flavor, localization test result, store listing
diff summary, rollout/halt criteria, and a clear manual-unverified list.
