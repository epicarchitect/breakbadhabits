# Security and privacy audit

Use for the static + dynamic security track of `release-audit`. Scope: OWASP MASVS/MASTG relevant
to a local-first habit tracker with no accounts/backend auth, plus Google Play / RuStore privacy
requirements. Every finding must cite `file:line` or an executed adb/aapt command output and show a
reachable security/privacy failure with a concrete actor, required privileges, access path and real
user loss. Check platform/modal/lifecycle constraints before claiming a collision or abuse path;
hypothetical hardening is `optional`, not an executable defect. Preserve broad fallback error
handling per `project-rules.md`; a generic security preference is not a reason to narrow catches or
add synchronization. Discard entirely (not even `optional`) findings whose only trigger is a
hand-crafted, corrupted or lab-only file/value the app never produces, or whose worst outcome is
limited to the same user's imported data (for example an impossible timestamp in a backup JSON that
crashes that restored habit); see the release relevance filter in `SKILL.md`.

**Threat model.** Local-first habit tracker with no accounts or backend. In scope: other apps and
intents, exported components, deep links, FileProvider, network/HTTPS, analytics and privacy
declarations, backup/export files the app produces or that are realistically corrupted/edited, and
store requirements. Out of scope: physical forensics, root, a device owner debugging their own app,
access from inside the app's private sandbox, hypothetical attackers without a concrete path, and
hand-crafted files with impossible values or other lab-only input the app cannot produce (even if
they crash a screen displaying that same imported data). Logically deleted rows whose raw bytes
remain in private storage are not a privacy leak when other apps, backup and export cannot reach
them; note them at most as `optional` hardening. If preventing such an out-of-model risk needs a
platform workaround, extra state or extra code, do not turn it into a `fix` finding.

Project surface:
- `AndroidManifest.xml` (main, `rustore` overlay), merged manifest per flavor.
- `MainActivity` (`exported=true`, `singleTop`, `adjustResize`, recents preview protection).
- Widget config activity + receiver (`exported=true`), `HabitsAppWidgetPinReceiver` (`exported=false`),
  `FileProvider`, `res/xml/file_paths.xml`, `data_extraction_rules.xml`, `locales_config.xml`.
- Shared code: `MainActivity.handleDeepLink`, `AppHost` deep-link handling, `BackupCodec`,
  `BackupTransfer`, `AndroidDataExporter`, `RemoteConfigStore`, `HttpClient`, `PurchasePlatform`,
  `ReviewPlatform`, analytics.
- Both flavors: `android-app/src/googleplay`, `android-app/src/rustore`, manifest placeholders.

## 1. Platform interaction (MASVS-PLATFORM)

- Enumerate exported components from the **merged** manifest of each flavor; fastest deterministic
  view is the bundled audit script (prints permissions, manifest flags, exported app vs SDK
  components, mapping):
  `python3 .agents/skills/release-audit/scripts/artifact_audit.py <apk>`
  It also works on `android-app/build/outputs/apk/<flavor>/release/*.apk`. For raw manifest use
  `android-app/build/intermediates/merged_manifests/<flavor><BuildType>/.../AndroidManifest.xml`,
  `apkanalyzer manifest print <apk>`, or `aapt2 dump xmltree <apk> AndroidManifest.xml`.
  Verify every exported component is intended and cannot be abused:
  - `MainActivity`: exported launcher + receives intents via `singleTop`/`onNewIntent`.
    `MainActivity.handleDeepLink` reads `habit_id`; check validation, missing/random/deleted habit,
    oversized/degenerate extras, repeated intents, cold vs warm start. Test with
    `adb shell am start -W -n <pkg>/<activity> --es habit_id <value>` and flags
    (`-f 0x...`, `--ez`, unexpected extras). No navigation to arbitrary content.
  - `HabitsAppWidgetConfigActivity`: exported `APPWIDGET_CONFIGURE`; verify it validates
    `EXTRA_APPWIDGET_ID`, handles unknown/foreign ids and malicious extras without crash or data
    change.
  - Widget provider/config components: verify their current exported status matches the Android
    widget contract; actions are limited to widget handling, with no unsafe extras, arbitrary
    PendingIntent targets or unintended data exposure. Explicit source/resource comments documenting
    intentional product/privacy behavior, including habit names on the home screen, are accepted
    product decisions; test for a concrete failure instead of reopening the choice.
  - Check SDK-added components (AppMetrica, Play Core, RuStore) in merged manifest for unexpected
    exported providers/receivers/activities and permissions.
- `PendingIntent`: every one uses `FLAG_IMMUTABLE` unless mutability is strictly required;
  `FLAG_MUTABLE` (e.g. widget success callback in `AndroidAppWidgetManager`) must have a documented
  reason and non-abusable intent/action. Verify request codes/update flags and that extras cannot
  redirect to arbitrary components.
- `FileProvider`: `exported=false`, `grantUriPermissions=true`; `file_paths.xml` exposes only
  `cache-path exports/`. Check export file names/paths are generated safely (no user path input),
  URI permission is temporary, cache files are cleaned up, no directory traversal on import.
- Implicit intents / chooser (`AndroidDataExporter`): only file picker/chooser with granted URI,
  no arbitrary URI from untrusted source.
- `enableOnBackInvokedCallback=false` is a current product/platform choice. Check back behavior
  separately in the UI track and respect any nearby intent comment; it has no security impact by itself.

## 2. Storage and privacy (MASVS-STORAGE / PRIVACY)

- `allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules` exclude all domains — verify
  on both flavors and in release. Flag any change that enables cloud backup/device transfer of
  habit data.
- Data stored locally: Room DB (`breakbadhabits.db`), app widget data/settings, DataStore/prefs,
  analytics identifier. Determine what is sensitive (habit names, event comments, times) and
  whether it is logged, exported, or visible outside the app (widgets, recents).
- Recents preview protection: verify `protectRecentAppsPreview()` covers all supported API levels
  (minSdk 31) and does not regress; check no screenshots in logs/artifacts contain private data
  beyond what's needed for the audit.
- Export/import: `BackupCodec` size limit, BOM/empty/whitespace, malformed JSON, unknown keys,
  format version older/newer, truncated names/comments, duplicate habit/event ids, orphan events,
  invalid ranges/counts and invalid UUIDs that a realistic file can contain; `BackupTransfer`
  reads/writes through SAF without path trust; failed import does not partially corrupt DB;
  exported file stored only in cache and cleaned after share. Do not require rejection of
  impossible hand-crafted values or report a crash limited to the imported file itself (see threat
  model and the release relevance filter).
- Shared preferences/database files are app-private; no `MODE_WORLD_READABLE`/external storage;
  `file_paths` minimal.
- Logging: no user content (habit names, comments), ids, emails, purchase data, tokens, or full
  exceptions with sensitive args in logcat; release logs inspected from a release build smoke.
- Secret hygiene (never print secret values): check tracked filenames and ignore rules without
  opening files:
  ```bash
  git ls-files | grep -Ei '(^|/)(secrets\.properties|local\.properties|\.env.*|.*\.(jks|keystore)|google-services\.json)$'
  git grep -IlE '(BEGIN (RSA|EC|OPENSSH) PRIVATE KEY|AIza[0-9A-Za-z_-]{35}|storePassword|keyPassword)' -- . ':!secrets.properties' ':!local.properties' ':!*.jks'
  ```
  First command must print nothing tracked; second lists files to inspect manually (use `-l`,
  do not print matched lines/values). Confirm `.gitignore` covers `secrets.properties`,
  `local.properties`, `.env*`, `*.jks`, `*.keystore`, `google-services.json`.
- Privacy disclosures: AppMetrica analytics actually collects data; Play Data Safety questionnaire
  and RuStore declarations must match permissions, analytics, local data, export/import, billing.
  Check privacy policy link in settings opens; no tracking beyond the configured SDK.
- No accounts/auth means account-deletion requirement does not apply; confirm app has no sign-in,
  profile server, or user identifiers beyond analytics installation id.

## 3. Permissions and manifest hygiene

- Verify every manifest permission is required by a real code path and declared in store forms:
  - `INTERNET`, `ACCESS_NETWORK_STATE` — used by remote config / analytics / store SDKs? Trace code
    and merged manifest; remove/justify unused permissions (Play policy: request only necessary
    permissions). In this repo check whether `POST_NOTIFICATIONS` is used at all: currently declared
    in main manifest with no notification code found — verify by grep/Android Lint; if unused,
    report as a privacy/Play-review finding.
  - Flavor differences from `artifact_audit.py`: Rustore release adds `RECEIVE_BOOT_COMPLETED`
    and a `VIEW` intent-filter on `MainActivity` (pay scheme
    `kolmachikhin.alexander.breakbadhabits.pay`) — verify `PurchasePlatform.handlePayIntent`/
    deep-link handling validates it and cannot grant premium from an unverified external intent.
    Google Play release includes Play/install-referrer permissions and SDK components; review
    the SDK exported components list (e.g. AppMetrica provider without permission,
    profileinstaller receiver with DUMP permission).
  - SDK-merged permissions: compare per-flavor merged manifests; report unexpected permissions.
- `locales_config.xml` declares only en/ru — matches app support.
- `queries` packages (`ru.vk.store`, `com.miui.home`) — verify they are needed and minimal for
  RuStore availability/widget pinning; no broad `<intent>` queries.
- `targetSdk`/`compileSdk` 37, `minSdk` 31: check Play target API current requirement before
  release; behavioral changes at target 37 (edge-to-edge, background, foreground services) tested.
- Network security: no cleartext traffic permitted (default false at target 37); verify all URLs
  are HTTPS (grep `http://` in source/manifest); no custom weak `networkSecurityConfig` or
  `usesCleartextTraffic=true`. Ktor client uses platform TLS; no custom trust manager/hostname
  verifier, no logging interceptor leaking bodies/headers, no hardcoded API keys/tokens in source.
  `BuildConfig.APPMETRICA_API_KEY` is embedded analytics SDK key — confirm it is not a secret with
  elevated privileges and is present only as expected.
- Build config: `debuggable=false` in release (verify `aapt2 dump badging`), no test-only exported
  components, no `android:debuggable`, no `StrictMode`/debug hooks in release, LeakCanary and
  Compose tooling are `debugImplementation` only, no debug flags in shipping manifest.

## 4. Code quality, payments, analytics (MASVS-CODE)

- Financial flows: Google Play Billing (`PurchasePlatform` in `googleplay`) and RuStore Pay
  (`rustore`) delegate signatures/validation to official SDKs; no client-side trust of price or
  entitlement from Intent extras. Verify app-side products, outcome handling, entitlement propagation
  and premium navigation with `android-emulator-qa/scripts/premium_mock.py`; label that evidence as a
  test store. Actual SDK/server validation remains manual without a store account. The test double
  lives only in an external androidTest APK and must never ship in release sources/artifacts.
  `handlePayIntent` handles only validated store callback intents and does not grant premium from an
  arbitrary app/deep link. Check `rustore` manifest pay scheme and exported activity behavior
  (should not be triggerable by an unrelated app to unlock premium). MainActivity has no intent
  filter for pay scheme in main manifest, verify overlay manifest.
- Remote config: parses untrusted network JSON with `ignoreUnknownKeys`; guard against crashes from
  missing/malformed fields, huge payloads, timeouts; no remote code/config that enables premium
  without validation or changes security behavior unexpectedly. Verify HTTPS endpoint.
- Database queries via Room DAO (no raw SQL string concatenation); exported backup validated before
  insert; duplicate handling and transactionality.
- Cryptography: no custom crypto/secrets storage needed; flag if new code stores tokens/keys in
  plain prefs or logs them.
- R8/release: minify + shrink enabled; mapping generated; inspect `proguard-rules.pro` and run the
  `r8-analyzer` skill; ensure no over-broad keeps weakening security/obfuscation unnecessarily, no
  reflection crashes in release smoke.
- Dependencies: versions in `gradle/libs.versions.toml`, no unknown/suspicious dependency added;
  check no new analytics/ads/permission-heavy SDK without review. There is no configured CVE scanner
  in the repo — state that explicitly instead of claiming one.
- Dynamic checks on emulator debug build: run the changed scenarios while capturing `adb logcat`;
  grep for secrets/PII/URLs; try malicious intents/deep links/widget config extras; confirm crash
  log clean. Install release APK for a smoke and inspect logcat for sensitive logging and R8 issues.

## Internal evidence to gather

Keep these for your own verification and for translating findings into human presentation text
(no raw artifact paths in visible fields):
- Merged manifest excerpts / aapt badging for both flavors (permissions, exported, debuggable).
- Commands/output for permission usage search and HTTP/secrets grep.
- Internal findings mapped to MASVS group (e.g. MASVS-STORAGE-1, MASVS-PLATFORM-1, MASVS-PRIVACY)
  or Play policy area, with `file:line` or artifact path; presentation findings get human
  `impact`/`fix` and only optional code `where`.
- List of checks impossible to automate (Play Console declarations, backend/SDK internals) as
  UNVERIFIED with manual steps in the presentation.
