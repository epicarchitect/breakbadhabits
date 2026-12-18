# Mobile design and QA checklist

Use this checklist for every screen, flow, paywall, onboarding step, or widget. Skip items that do
not apply and say why.

## 0. Concept work (design or redesign only)

- [ ] Research was done before proposing concepts.
- [ ] Five distinct concepts were proposed, not five color variants.
- [ ] Each concept has a name, one-line idea, pros/cons, and a reference note.
- [ ] Concepts were rendered as HTML mockups in a phone-sized frame, with the same content and the
  app's dark tokens.
- [ ] Concepts were compared in a real browser render.
- [ ] The user chose a concept before implementation started.
- [ ] Small UI fixes that did not change the concept skipped this step.

## 1. Brief and audience

- [ ] The screen has one primary job and one primary action.
- [ ] The audience and context are stated: one hand, on the go, in bed, at the gym.
- [ ] The platform is stated: iOS, Android, or both.
- [ ] Real content and placeholder content are separated.
- [ ] Existing constraints are named: navigation, theme, paywall rules, localization, accessibility.

## 2. Layout and ergonomics

- [ ] Primary actions are reachable with a thumb on a large phone.
- [ ] Critical actions are not reachable only from a top corner.
- [ ] Touch targets are at least 44×44 pt on iOS and 48×48 dp on Android.
- [ ] Spacing follows a 4/8 dp rhythm, not arbitrary values.
- [ ] Safe areas cover the status bar, home indicator, cutouts, and gesture navigation.
- [ ] The keyboard does not cover the active field or the primary action.
- [ ] Content is readable at narrow widths and does not rely on fixed widths.
- [ ] Destructive actions are visually and spatially separated from frequent taps.

## 3. Typography and color

- [ ] Type roles come from `MaterialTheme.typography`; no ad-hoc font sizes.
- [ ] Body copy is at least 14 sp on Android and 17 pt on iOS; smaller roles are reserved for badges
  and secondary metadata.
- [ ] Text scales to 200% without clipping or overlap.
- [ ] Line length is comfortable on a phone; no dense paragraphs.
- [ ] Body contrast meets 4.5:1; large text and UI components meet 3:1.
- [ ] Color is never the only way to convey meaning.
- [ ] The dark theme has enough surface separation and does not rely on pure black everywhere.
- [ ] One accent color carries attention; the rest is quiet.

## 4. Navigation

- [ ] Bottom navigation has 3–5 destinations.
- [ ] Tablets and foldables use a navigation rail or expanded navigation where appropriate.
- [ ] Back behavior is predictable on Android and iOS.
- [ ] Android predictive back is not broken.
- [ ] iOS swipe-back works where a push navigation is used.
- [ ] Sheets are used for contextual tasks, not for primary destinations.
- [ ] The current location is visible in the navigation.
- [ ] Scroll position, focus, selection, and top bar survive state changes.

## 5. States and feedback

- [ ] Loading: skeleton for content, spinner only for short waits.
- [ ] Empty: explains what will appear and invites the first action.
- [ ] Error: says what happened, what to do next, and offers retry.
- [ ] Offline: explains the limitation and preserves unsent work.
- [ ] Success: confirms the result without a modal when inline feedback is enough.
- [ ] Disabled: explains why the action is unavailable.
- [ ] Permission denied: offers a path to settings or an alternative.
- [ ] No dead ends; every state has a next step.
- [ ] Destructive actions ask for confirmation or offer undo.

## 6. Forms and input

- [ ] The keyboard type matches the field.
- [ ] Autofill and password managers work.
- [ ] Labels are visible; placeholders are not the only label.
- [ ] Validation happens at the right time, not on every keystroke.
- [ ] Errors appear next to the field and explain the fix.
- [ ] The primary action stays reachable while the keyboard is open.
- [ ] The form preserves entered data on rotation or process death where expected.

## 7. Onboarding and permissions

- [ ] The first screen shows value before asking for anything.
- [ ] Onboarding is skippable.
- [ ] Permissions are primed in context, not requested on launch.
- [ ] There is a path for "not now" and a way to recover later.
- [ ] The onboarding does not repeat what the interface already explains.

## 8. Paywall and monetization

- [ ] Price, billing period, trial length, and renewal terms are clear.
- [ ] Restore purchases is visible.
- [ ] Dismiss is available and not hidden.
- [ ] The paywall does not use fake urgency, fake discounts, or confusing toggle patterns.
- [ ] The selected plan is obvious.
- [ ] The paywall follows the platform's subscription rules.
- [ ] The free path remains usable and understandable.
- [ ] Close remains reachable; the primary CTA is pinned and does not scroll off-screen.

## 9. Widgets

- [ ] The widget is glanceable in one second.
- [ ] It has one primary action, not a miniature app.
- [ ] It deep-links into the right screen.
- [ ] It shows a stale or unavailable state honestly.
- [ ] It respects the system's size modes and dark theme.
- [ ] It does not depend on a network call to show its core value.

## 10. Motion and haptics

- [ ] Motion has a purpose: explain a change, confirm an action, or direct attention.
- [ ] Transitions are short enough not to block the next action.
- [ ] Reduced motion is respected.
- [ ] Haptics confirm meaningful actions and errors, not every tap.
- [ ] There is no decorative animation loop that competes with content.

## 11. Accessibility

- [ ] Every interactive element has a semantic role.
- [ ] Images and icons that carry meaning have content descriptions.
- [ ] Decorative images are excluded from the accessibility tree.
- [ ] Focus order follows the visual order.
- [ ] Screen reader labels are short and specific.
- [ ] Switch access and keyboard navigation work where relevant.
- [ ] Text scaling, bold text, and high contrast do not break the layout.
- [ ] Touch targets and spacing pass the platform checks.

## 12. Localization

- [ ] Russian and English strings are in parity.
- [ ] Text expansion of 30–40% does not clip buttons or cards.
- [ ] Plurals, dates, numbers, and units use the platform formatters.
- [ ] The layout does not depend on English word length.
- [ ] RTL is considered if the app adds an RTL locale.
- [ ] iOS `ru.lproj` is updated when platform-level text changes.

## 13. Adaptive layout

- [ ] `WindowSizeClass` or `currentWindowAdaptiveInfoV2` drives the layout.
- [ ] Phone, tablet, and fold widths are checked.
- [ ] List-detail or supporting-pane layouts are used where they reduce navigation depth.
- [ ] Fold posture and hinge do not hide controls.
- [ ] State is preserved when the window resizes or the device folds.
- [ ] The layout does not branch on device model.

## 14. Platform fit

- [ ] iOS uses iOS navigation, sheet, and back conventions.
- [ ] Android uses Material 3, edge-to-edge, and predictive back conventions.
- [ ] Icons and controls use the platform's expected weight and alignment.
- [ ] System UI, status bar, and navigation bar treatment match the platform.
- [ ] The shared Compose code does not force one platform's behavior onto the other without a
  reason.

## 15. Compose implementation

- [ ] Colors, typography, shapes, and surfaces come from `MaterialTheme`.
- [ ] The dark-only `AppTheme` is respected; a light theme is a separate product decision.
- [ ] Standard Material components are used; wrappers exist only for their own logic.
- [ ] Previews cover normal, loading, empty, error, locked/premium, selected, and saving states
  where relevant. This is a development-design gate; `release-audit` excludes IDE preview coverage
  and preview-only code from release findings.
- [ ] Previews use `PreviewTheme` and fake data; no real database, network, or payments.
- [ ] `fontScale` 1.0, 1.3, 1.5, and 2.0 are checked.
- [ ] The screen has no unnecessary new layers, model copies, mappers, or single-use abstractions.
- [ ] The diff follows `AGENTS.md` and the custom Detekt rules.

## 16. Review and evidence

- [ ] A screenshot or rendered preview was reviewed.
- [ ] The result was compared with the 3–5 references.
- [ ] The design rationale names what was borrowed and what was rejected.
- [ ] One decorative element was removed if it did not serve the brief.
- [ ] `./gradlew check` passes.
- [ ] The final report states what was verified and what was not.

## 17. Project-specific gates

- [ ] `git status --short` and `git diff` were read before editing.
- [ ] Foreign changes were not touched.
- [ ] `./gradlew check` was run after code changes.
- [ ] Detekt warnings are not hidden with baselines or suppressions.
- [ ] `values` and `values-ru` keys are in parity.
- [ ] `ios-app/app/ru.lproj` is updated when platform text changes.
- [ ] Preview coverage was updated when the UI changed. This applies to design/development work;
  `release-audit` does not report IDE preview coverage or preview-only architecture.
- [ ] Font scale, fold, keyboard, gesture/3-button navigation, cutout, scroll, focus, selection, and
  top bar were checked.
