---
name: design
description: Mobile app UI/UX design guidance for Android, iOS, and Compose Multiplatform. Use when designing or redesigning screens, flows, onboarding, paywalls, widgets, or a visual system. Covers concept exploration, reference research (Pinterest, Mobbin, Page Flows, app stores), Apple HIG, Material 3, UX research, typography, color, motion, accessibility, adaptive layouts, and platform conventions.
license: Complete terms in LICENSE.txt
---

# Mobile Product Design

Act as a mobile product design lead. The result should feel like a shipped app, not a web page
placed inside a phone frame. Be deliberate about hierarchy, touch ergonomics, platform conventions,
and the one thing a person should remember about the screen.

This skill is adapted from Anthropic's `frontend-design` for mobile product work. It is
project-aware: the app is Compose Multiplatform (Android + iOS), Material 3, dark theme, Russian and
English.

## 1. Pin the brief before designing

Answer these before proposing a direction:

- Who uses this, on what device, in what context (one hand, on the go, in bed)?
- What is the one job of this screen or flow?
- What is the primary action, and what is secondary?
- What platform conventions apply (iOS, Android, both)?
- What content is real, and what is placeholder?
- What must not change (existing navigation, theme, paywall rules, accessibility)?

If the brief is incomplete, propose one concrete audience, context, and primary job, state it as an
assumption, and design against it.

## 2. Research before pixels

Collect 3–5 references from at least two different sources. Prefer shipped apps over concept shots.
Write down what you borrow and what you reject.

- **Pinterest** — visual mood, palette, typography, composition. Search queries like
  `habit tracker app ui`, `onboarding mobile app`, `paywall mobile`, `dark mode habit app`. Save to
  a private board. Use it for direction, not for interaction truth.
- **Mobbin** — shipped screens and flows; filter by category and platform.
- **Page Flows** — onboarding, paywall, checkout, permission, and empty-state flows.
- **UI Sources, Refero, Screenlane, Pttrns** — mobile patterns and screens.
- **App Store and Google Play** — real screenshots and reviews. Negative reviews reveal UX pain
  faster than any mood board.
- **Dribbble and Behance** — visual style only. Many concepts ignore platform constraints, keyboard
  behavior, and real content.
- **Figma Community** — UI kits and design systems; check the license before reusing.

Then read the sources that carry actual rules or evidence:

- **Apple Human Interface Guidelines** — layout, navigation, typography, color, motion,
  accessibility.
- **Material 3** — foundations, components, styles, accessibility, Material 3 Expressive.
- **Nielsen Norman Group** — mobile and tablet research.
- **Baymard Institute** — mobile e-commerce, forms, checkout, and flow research.
- **WCAG 2.2 and WAI Mobile** — accessibility requirements.
- **Refactoring UI, Laws of UX, Designing for Touch, Mobile First, Atomic Design, The Design of
  Everyday Things** — craft lenses, not platform law.

Check the latest HIG and Material updates, plus one or two recent NN/g or Baymard articles on the
specific pattern. Date the claims in your rationale. Never write "research shows" without a link.

Full links and usage notes: `references/research-and-guidelines.md`.

## 3. Concept work: five directions, one choice

For a new screen, a redesign, or a visual direction, do not implement the first idea. Run a concept
pass:

1. Research first, as above.
2. Propose **five distinct concepts**, not five color variants. Vary layout, hierarchy, navigation
   treatment, card composition, typography, motion, and the one memorable element. Keep platform
   conventions.
3. For each concept, write:
    - a name and a one-sentence idea;
    - two or three pros and two or three cons;
    - which reference inspired it and what you deliberately changed.
4. Render the concepts as **HTML mockups in a phone-sized frame** (about 390×844), with the same
   real content and the app's dark tokens. Put them on one comparison page or a small index, open it
   in a browser, and compare them in a real render. A rendered comparison is more reliable than a
   paragraph.
5. Recommend one concept and explain why, but do not implement until the user chooses.
6. After the choice, implement only that direction. Keep the rejected concepts as notes; do not
   merge them into a Frankenstein.
7. Small fixes to an existing UI that do not change the concept do not need five concepts.

Why this works: it makes the decision explicit, forces real alternatives, and catches hierarchy and
spacing problems before Compose code exists.

## 4. Refine the chosen direction

Create a compact token system before building:

- **Color** — 4–6 named roles mapped to `MaterialTheme.colorScheme`; one accent; semantic
  error/success/warning; check contrast in the dark theme.
- **Type** — a clear scale from `MaterialTheme.typography`; weights and roles, not a new font per
  screen.
- **Spacing and shape** — a 4/8 dp rhythm and a small set of radii from `MaterialTheme.shapes`.
- **Motion** — one purposeful transition language; respect reduced motion.
- **One memorable element** — a chart, a progress treatment, a stage transition, an illustration, a
  type moment. Spend boldness there and keep the rest quiet.

Avoid generic AI mobile tells unless the brief explicitly asks for them:

- cream background + high-contrast serif + terracotta accent;
- near-black background + one acid-green or vermilion accent;
- identical rounded cards for every kind of content;
- glassmorphism, blur, and gradient blobs everywhere;
- all-caps eyebrow labels above every heading;
- a floating pill navigation bar with blur;
- generic 3D icons or stock illustrations;
- everything centered, with tiny gray captions;
- more than one accent color competing for attention.

Platform conventions win over novelty. A distinctive app still behaves like an iOS app on iOS and an
Android app on Android.

## 5. Structure the mobile experience

- One primary action per screen. Use progressive disclosure for the rest.
- Keep frequent actions inside the thumb zone. Avoid making a critical action reachable only from a
  top corner on a large phone.
- Touch targets: at least 44×44 pt on iOS and 48×48 dp on Android.
- Respect safe areas: status bar, home indicator, cutouts, keyboard, and gesture navigation.
- Navigation: 3–5 bottom destinations on phones; navigation rail or expanded navigation on tablets
  and foldables; sheets for contextual tasks; predictable back behavior.
- Design every state: loading, empty, error, offline, success, disabled, permission denied. No dead
  ends.
- Forms: correct keyboard type, autofill, inline validation, errors next to the field, keyboard
  avoidance.
- Onboarding: value before permission; skippable; permission priming; a path for "not now".
- Paywall: clear price, trial, renewal, restore purchases, and dismiss. No fake urgency or dark
  patterns.
- Widgets: glanceable, one primary action, deep link into the right place, honest stale state.

Detailed checklist: `references/mobile-checklist.md`.

## 6. Fit the platform

Shared Compose Multiplatform code does not mean identical platform behavior.

- **iOS** — large titles, tab bars, sheets, swipe-back, safe-area spacing, haptics, SF-style icon
  weight and optical alignment.
- **Android** — Material 3 components, predictive back, edge-to-edge, navigation bar/rail, dynamic
  color where appropriate, Android widget behavior.
- Use platform conventions for back, sheets, transitions, and system UI. Do not force an iOS pattern
  onto Android or the reverse without a stated reason.
- Test the result on both platforms when the environment allows it.

## 7. Build it in Compose

- Use `MaterialTheme.colorScheme`, `MaterialTheme.typography`, and `MaterialTheme.shapes`. Do not
  hardcode colors, radii, typography, or surfaces that already exist in the theme.
- The app currently has a dark-only `AppTheme`. Do not invent a light theme ad hoc; if the brief
  needs one, propose it as a product change with its own tokens.
- Use standard Material components. Create a wrapper only when it carries its own repeated behavior
  or logic. One-off blocks stay near the screen.
- Same semantic blocks share a container and inner padding; pass the difference as a parameter, not
  a copy.
- Primary and secondary actions use common controls with one height and shape. Do not rebuild a
  button from `Surface` or `Box`.
- Visual similarity does not make blocks one entity. Do not reuse a domain component in another
  domain or change its contract for a new feature.
- Add a component to the shared kit only for a repeated pattern.
- Adapt with `WindowSizeClass` and `currentWindowAdaptiveInfoV2`; do not branch on device model.
- Use `WindowInsets` for safe areas and the keyboard. Check gesture and 3-button navigation,
  cutouts, and fold postures.
- Add `@Preview` for the normal state and the important edge states, using `PreviewTheme` and fake
  data. Never use the real database, network, or payments in a preview. When this skill is invoked by
  `release-audit`, apply its release filter instead: IDE preview coverage and preview-only code are
  excluded from findings, and user-facing widget-picker preview resources remain in scope.
- Check `fontScale` 1.0, 1.3, and 1.5. Check phone, tablet, and fold widths. Scales above 1.5
  (for example 2.0) are outside the required design check matrix.
- Preserve scroll position, focus, selection, and the top bar when state changes.
- Keep Russian and English in parity: `composeResources/values` and `values-ru`, plus iOS `ru.lproj`
  when text is added.

## 8. Critique before declaring done

- Review a screenshot or rendered preview; a picture catches hierarchy and spacing errors that code
  review misses.
- Check: one clear focal point, readable contrast, touch targets, thumb reach, state coverage,
  motion purpose, and copy.
- Compare against the references. Name what you borrowed and what you deliberately rejected.
- Remove one accessory. If a decoration does not serve the brief, cut it.
- Report what you verified and what you could not verify. Do not claim a visual check you did not
  run.

## 9. Write for the interface

- Write from the user's perspective, in plain language. Name things by what people recognize, not by
  how the system is built.
- Use active voice and sentence case. A button says exactly what happens: "Save changes", not
  "Submit".
- Keep the same action name through the flow: "Publish" produces "Published".
- Errors explain what happened and what to do next. They do not apologize and they are never vague.
- An empty screen is an invitation to act, not a mood piece.
- Keep copy short enough for one line on a small phone and for Russian text expansion.

## 10. Project gates

Before finishing, verify against the project's own rules:

- `AGENTS.md` — no DI, no architecture layers, no mappers, no premature abstractions, direct DAO,
  standard Material components.
- `./gradlew check` — Detekt with warnings as failures and the custom rules (`NoContentDescription`,
  `PreviewRequired`, `NoDefaultArguments`, `NoSingleUseAlias`, and others).
- Preview coverage for changed UI.
- Localization parity between `values` and `values-ru`.
- `fontScale`, fold, IME, cutout, scroll, focus, and top-bar checks.
- No real database, network, or payments in previews.

## References

- `references/research-and-guidelines.md` — platform guidelines, research, inspiration sources, and
  how to use them.
- `references/mobile-checklist.md` — the detailed mobile design and QA checklist.
- `AGENTS.md` — repository rules that override generic design advice.
