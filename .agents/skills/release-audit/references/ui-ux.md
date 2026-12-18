# UI/UX and edge-case audit

Use for the UI/UX static + visual track of `release-audit`. The app has no designer; judge against
objective usability rules, the project's own design system, and rendered screenshots. Baseline:
`.agents/skills/design/SKILL.md` and `references/mobile-checklist.md`; this file is the release-QA
checklist on top of it.

Project UI facts:
- Dark-only `AppTheme` in `uikit/AppTheme.kt`: colors/typography/shapes come from `MaterialTheme`.
  Existing tokens: button height 48.dp, shape `extraLarge` (28.dp), primary button horizontal
  padding 18.dp, common gaps 10.dp; do not demand a refactor of existing tokens, check consistency
  in changed UI.
- Shared UI is Compose Multiplatform in `multiplatform/src/commonMain`; adapt via
  `AdaptiveContent`/`AdaptiveContentWidth`, `WindowSizeClass`/`currentWindowAdaptiveInfoV2`;
  never device checks (`NoDeviceChecks`).
- Project rule `NoContentDescription`: `contentDescription` is banned; controls must be labeled by
  visible text, standard icons get `null`. If a control is icon-only and unlabeled, check nearby
  comments and the existing product pattern before judging it; documented intentional behavior is
  accepted. Never suggest adding `contentDescription` (it violates Detekt). The UI tree script flags
  unlabeled clickables.
- Locales: EN/RU; `composeResources/values*`; `LocalizationResourcesTest` checks key/placeholder/
  plural parity. Russian expansion must be checked visually.
- Screen map for scenario selection:
  - Dashboard: top bar add/settings, empty state, habit grid, reorder drag, premium habit-limit dialog.
  - Habit editing/creation: name input, icon picker, templates, last event date, validation, delete dialog.
  - Habit details: stage, progress, calendar, histogram, risk map, widget install banner, premium offer cards.
  - Event records details + event record bottom sheet: add/edit/delete, date/time chips/pickers, custom duration, comment input, validation, saving.
  - Paywall: plans, price/trial/renewal, restore, close, unavailable store, premium status dialogs.
  - Settings: premium/status, data import/export, privacy, about, other apps, widgets sections, update/review items, dialogs.
  - Widget config/pin screens and launcher widget preview.
  - Deep-link destination and not-found habit behavior.

## Static UI review

Scan changed UI files for:
- Hardcoded colors (`Color(0x...)`, `Color.White/Black`) outside `AppTheme`; hardcoded radii/shapes;
  ad-hoc `TextStyle`/fontSize instead of `MaterialTheme.typography`/`shapes`.
- Spacing/padding values inconsistent with neighboring components or a clear 4/8dp rhythm; list
  every hardcoded `.dp`/`.sp` literal in changed UI files as context, then flag only real
  inconsistency/alignment risk (do not treat every literal as a bug).
- Fixed widths/heights that break at `fontScale` 2.0 or narrow widths; text not allowed to wrap or
  clipped (`maxLines` with no ellipsis, `BasicText`, fixed button width); `singleLine` where RU text
  expands.
- Touch targets below 48dp, tiny clickable icons/parent hit area smaller than visual; icons without
  visible text label (per `NoContentDescription`, visible text is mandatory; interactive icon
  without text is a finding).
- Insets/edge-to-edge: missing `WindowInsets`/`navigationBarsPadding`/`imePadding`/`safeDrawing`
  for bars, sheets, keyboard, cutout; content under system bars or bottom action covered by
  navigation bar/IME; hardcoded status-bar padding.
- State coverage: loading/empty/error/offline/disabled/premium-locked/saving/success; missing
  loading state on actions, button not disabled during async save (double submit), missing
  confirmation for destructive actions, missing error next to field, dead-end states.
- Forms: keyboard type/IME action, focus order, next/done actions, validation timing, error
  placement, preserving draft on rotation/process death, no accidental dismiss losing data.
- Lists/grids: lazy keys stable, content padding for last item under nav bar/CTA, FAB/CTA overlap,
  drag-reorder conflict with scroll, scroll position retention, nested scroll in sheets.
- Accessibility: per `AGENTS.md`, TalkBack is not supported — do not require screen-reader/TalkBack
  behavior or suggest content descriptions. Check visible textual labels, touch targets,
  selected/checked state on custom controls (e.g. custom chips/count input/date-time chips), color
  not being the sole indicator, and contrast of text on surfaces (tokens: body text `onBackground`
  on `background`, secondary `onSurfaceVariant`).
- Copy: meaning, grammar, consistency, units, action naming, EN/RU parity; no truncation risk;
  errors explain what to do; paywall transparent (price, period, trial, renewal, restore, close).
- Adaptive: `AdaptiveContent` max width, phone/tablet/fold layout, landscape does not waste/break
  layout, no orientation/device branch; widget sizes/resize behavior.

## State and offer eligibility (mandatory for changed UI)

Before calling a state PASS, build an internal **state × element visibility matrix** for the whole
screen, including unchanged components that share the state with changed UI:

- Rows: zero/empty, populated, loading/error where reachable, free/premium and dismissed/installed or
  completed states relevant to the component.
- Columns: primary content and actions plus every conditional banner, offer, upsell and secondary
  CTA. Record each element's visibility predicate and the product reason it belongs in that state.
- Read the predicates of all sibling offers, even when their files are unchanged or rename-only.
  Read nearby source/resource comments as well: an explicit statement of intentional behavior is the
  product reason, not an implementation-derived assumption.
- A component-level review cannot establish that its host screen makes sense.

Derive `expected` from a user goal, an existing product rule or a deliberate consistency decision.
Explicit product-intent comments in source/resources and commit rationale count as such a decision;
when the rendered behavior matches the comment, mark the case against that expectation and do not
reopen it. Never derive expected behavior merely by copying what the implementation renders. If the
only reason for an element's presence is "the new code puts it there", product intent is unverified
and the case cannot be PASS. Do not manufacture a layout finding while leaving the applicability
question unanswered: first decide whether the element belongs in the state, using any documented
intent, then assess its geometry if it stays.

For habit details, explicitly compare **zero events** with a populated habit. Include the empty-state
primary action, widget install banner, histogram/risk-map/premium offers and every other conditional
block in the same matrix. A lone widget or promotional offer in the zero-event state while sibling
offers are suppressed needs a product rationale. If an explicit source/resource comment or commit
rationale supplies it, accept that policy and verify implementation matches; otherwise the
inconsistency is a defect. Test this at the host-screen level even when the other offer files were
not changed.

For every changed conditional surface, execute at least one **state-contrast case** (for example,
empty versus populated). Capture both states, enumerate expected present **and absent** elements,
and use UI-tree negative assertions where possible. A screenshot that proves the new element is
visible does not by itself prove that it should be visible; documented product intent supplies the
missing rationale. The evidence verifier must challenge this matrix and reject PASS claims based
solely on implementation-derived expectations.

## Visual review of screenshots (mandatory for runtime)

For every changed screen/state, open the PNG with `ReadMediaFile` and judge:

1. **Hierarchy and composition** — one clear focal point/primary action; grouping and alignment
   (shared left/right edges); consistent content padding across screens; no floating orphan
   elements; date/time pickers, sheets, dialogs visually attached to context.
2. **Spacing and rhythm** — consistent gaps inside a card/section and between sections; edge
   padding not doubled; button heights/radii consistent; chips/inputs align; no cramped or
   excessive whitespace; text baselines align; icon optical size matches text.
3. **Clipping/overlap** — no text clipped/truncated mid-word/ellipsized unexpectedly, no overlap
   with icons/cards/system bars/IME/cutout, no off-screen primary action; long RU/EN strings and
   fontScale 2.0 still readable and reachable. A resource/source comment may explicitly document an
   intentional visual trade-off, including widget-picker clipping; accept matching behavior instead
   of reopening the decision.
4. **State and feedback** — selected/disabled/loading states visibly distinct; errors visible next
   to the field; empty state gives one clear next action; save/delete feedback; buttons disabled
   while saving; destructive actions separated/confirmed. Compare all visible offers and secondary
   actions with the state × element matrix; flag orphaned promotional content and unjustified
   differences between sibling branches.
5. **Keyboard** — active field visible above keyboard, not covered by IME; primary action reachable
   (scrollable or pinned above IME); bottom sheet content scrolls with keyboard; back hides
   keyboard before navigating; no layout jump hiding context.
6. **Adaptive layouts** — phone portrait/landscape, tablet, fold inner display: content uses width
   sensibly (max reading width, grids adjust), no stretched single-column form across 2688px, no
   clipped controls at fold/landscape; system nav/cutout safe.
7. **Platform conventions / polish** — Material 3 components, ripple/selection, back behavior,
   top bar consistent, dialog/sheet scrim, corner radii from theme, widget preview/dark theme, no
   debug placeholders/lorem/TODO.
8. **Completeness vs expected state** — check for missing elements (field label, error text, CTA,
   close/back, selected indicator, loading/disabled cue) and extra/unrequested elements (stray
   spacers, duplicated labels, debug overlays). Compare borders/shapes (stroke widths, radii,
   elevation/container vs outline), icon identity/size/alignment, and exact surface/text colors
   against `AppTheme` tokens. If a previous release/run screenshot of the same screen/state exists
   in `build/release-audit` or user-provided references, compare side by side and report only real
   regressions. Ignore dynamic content (status-bar clock, network/battery icons, shimmer frame)
   unless it is app-rendered; capture screenshots at the same state for fair comparison.

Screenshot naming: `NN-screen-state-device-ext.png`, e.g.
`03-habit-edit-keyboard-pixel-landscape-ru-font150.png`. Keep important states (empty, error,
keyboard, font2.0, tablet, landscape, paywall).

## Edge-case checklist (risk-based on changed flows)

Select the applicable checks using
`.agents/skills/android-emulator-qa/references/runtime-emulator.md` and record them in
`evidence.json.coverage`.
The project's required UI baselines remain mandatory for changed UI; unrelated dimensions do not
need coverage rows, while a consciously excluded related dimension needs `N/A` with a reason.

- **fontScale** 1.0, 1.3, 1.5, 2.0 on phone; check all changed screens/buttons/chips/dialogs/sheets.
- **Orientation** portrait ↔ landscape; content not clipped, state/scroll/selection/focus/top bar
  preserved; dialogs/sheets after rotation.
- **Keyboard**: every text input (habit name, event comment, custom duration, etc.): IME type,
  field + primary CTA visible, scroll to focused field, back closes IME first, sheet behavior,
  no submit-on-Enter bug.
- **Locales** EN ↔ RU (app locale): all changed strings present, no clipping, dates/plurals/units,
  RU expansion; system locale change while app open; `values` vs `values-ru` parity.
- **Devices/windows**: Pixel_7_Concept, Pixel_Tablet, Foldable_4-3_inner_display; fold posture if
  simulatable; split-screen/narrow window (`wm size`/`$DEV resize 720x1280`), cutout, gesture
  + 3-button navigation; widget sizes.
- **Scroll/state**: long lists (many habits/events), top/bottom padding, pull to end, scroll
  retained after opening details/paywall/settings and returning, after rotation and font change;
  dashboard drag-reorder at edges; sheet scroll vs parent.
- **Lifecycle**: background/foreground, screen off/on, process death while on a nested screen
  (navigation restore), activity recreation ("Don't keep activities"), deep link cold/warm,
  dialogs across config changes.
- **Inputs/boundaries**: empty/whitespace/max-length name (30/31) and comment (1000/1001), free
  habit limit 3→4, invalid calendar dates, time ranges crossing midnight/future time, duration
  counts max/min, double tap save/add, rapid back during animation/save, delete confirmation
  cancel/confirm, duplicate import, malformed backup file.
- **States/cancellation**: empty dashboard, habit details with zero events (including the full offer
  visibility matrix), free habit limit dialog, premium offer cards, paywall available vs unavailable
  store, loading skeletons, error states where reachable, offline remote config (`$DEV network
  offline`), cancelled SAF file picker, denied/cancelled widget pin or store unavailable — no stuck
  loading/dead end.
- **Date/time**: day/month boundary, month with 28/29/30/31 days, leap year, timezone/date change
  while app open (`AppTimeZone` captured at startup — verify and report behavior), clock ticks/
  stage progress, calendar selection.

## Deliverable

Findings with screenshot path/UI dump report, screen + state + device, expected vs actual,
severity, and minimal fix direction. Mark checks not performed as UNVERIFIED with reason. Do not
report a visual issue from code alone as if you saw it; say "static risk, needs screenshot".
