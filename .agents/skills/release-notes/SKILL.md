---
name: release-notes
description: >-
  Prepare user-facing store release notes ("Что нового" / "What's new", changelog) for Break Bad
  Habits: one shared plain-text RU/EN pair for Google Play and RuStore, validated for the
  500-character limit, matching structure and no internal terms, store names or links. Also owns
  automatic release scope detection (last versionCode raise, commits, changed and ignored files)
  used by release-audit. Use whenever the user asks to write, draft or update release notes,
  store "what's new", changelog, "Что нового", "текст для магазина", "описание обновления",
  "release notes", "store notes", "Google Play" or "RuStore" update text, even when the request
  seems small, quick or phrased as a question. In release-audit runs, use this skill for the
  detected release boundary and validated store-notes pair.
---

# Release Notes

Write honest, user-facing "What's new" text for Break Bad Habits from the actual release scope.
This skill owns release-notes authoring plus the shared release scope detector; it does not audit
the whole release or generate the audit presentation.

## Guardrails

- Read `AGENTS.md`, `git status --short` and `git diff` first. Do not touch foreign changes.
- Do not run git-mutating commands unless the user explicitly asks. Do not read or print
  `secrets.properties`, `local.properties`, `.env*` or keystores.
- Do not edit app code or `AGENTS.md`. Keep working artifacts out of tracked paths.
- Store publishing and pasting text into store consoles is always a manual step for the user.

## 1. Detect the release scope

Run the shared helper from the repository root (human-readable, or `--json` for structured data):

```bash
python3 .agents/skills/release-notes/scripts/release_scope.py
python3 .agents/skills/release-notes/scripts/release_scope.py --json
```

The script auto-detects the boundary from the **last commit that raised `versionCode`** in
`android-app/build.gradle.kts` (history of that file). Scope = relevant app commits after that
boundary (`boundary..HEAD`) plus working-tree app changes. Non-app paths such as `.agents/`,
skills, docs, `AGENTS.md`, design, tooling and build outputs are listed as ignored context and
excluded from the scope.

JSON fields: `boundary` (`hash`, `short`, `date`, `subject`, `signal`), `versions` (working/HEAD
`versionCode`/`versionName`), `commits`, `commit_files`, `worktree_files`, `ignored_files`,
`has_relevant_changes`.

- Use `--base <ref>` **only** when the user explicitly supplies a base. Do not ask the user for a
  base and do not invent one.
- If the script falls back to a tag, upstream or `HEAD` because no `versionCode` raise was found,
  state that assumption in the final response when it matters.
- If `has_relevant_changes` is false (human output: `NO_RELEVANT_APP_CHANGES`), tell the user there
  are no app changes since the boundary and that there is nothing new to announce. Do not invent
  release notes.
- In release-audit mode the caller supplies the detected boundary and `AUDIT_OUT`; reuse them and
  do not re-run scope detection with a different base.

## 2. Inspect the scoped changes

Read the actual commits and diff before writing anything:

```bash
git --no-pager log --oneline <boundary>..HEAD -- <paths>
git --no-pager diff <boundary>..HEAD -- <paths>
git --no-pager diff HEAD -- <paths>
```

Also inspect untracked app files from `worktree_files`. Include only **user-visible changes**
from the candidate build: new features, visible fixes, UX or copy changes the user will notice.

- Do not invent features, benefits or wording that the diff does not support.
- Do not turn internal refactoring, build/dependency/test/Detekt/security hardening or file paths
  into user-facing features. If a change is only internal, omit it unless its user-visible
  effect is clear from the code.
- If there are app changes but none are user-visible, write an honest generic stability/bug-fix
  line instead of inventing features, for example:
  `Улучшения стабильности и исправления ошибок.` / `Stability improvements and bug fixes.`

## 3. Write and validate the store notes

Rules (the validator is the single source of truth for exact checks; fix it until it passes):

- One RU/EN pair for **both Google Play and RuStore**; the same text is pasted into both stores.
  No store names, no store-specific variants and no platform-specific wording.
- Plain text only: no HTML, Markdown (`**`, `#`, `- ` lists, links), URLs or code formatting.
  Short sentences or `• ` bullet lines are fine.
- RU and EN must have matching structure: same number of non-empty lines and bullet lines, with
  equivalent meaning.
- Aim for 3–5 short bullets where appropriate. Limit: **500 Unicode characters per language,
  including spaces and newlines** (Google Play limit; RuStore allows more, so the pair fits both).
- No internal/dev terms (Detekt, R8, ProGuard, Kotlin, Compose, APK/AAB, DAO, Room, versionCode,
  refactor, exception, manifest and similar); describe user-visible outcomes in plain language.

Choose the output directory:

- If the caller supplies `AUDIT_OUT` (release-audit mode), use `$AUDIT_OUT/store-notes`.
- Otherwise use `build/release-notes/<run-id>/store-notes` for a standalone request.

```bash
RUN_ID="$(date +%Y%m%d-%H%M%S)"
NOTES_DIR="${AUDIT_OUT:-$PWD/build/release-notes/$RUN_ID}/store-notes"
mkdir -p "$NOTES_DIR"
```

Write `$NOTES_DIR/ru.txt` and `$NOTES_DIR/en.txt`, then validate:

```bash
python3 .agents/skills/release-notes/scripts/store_notes_check.py \
  --ru "$NOTES_DIR/ru.txt" --en "$NOTES_DIR/en.txt"
```

Exit code 0 means the pair is valid; `--json` gives machine-readable counts and errors. Fix all
reported errors and re-run until valid. Never bypass, suppress or edit around a failing check,
and never override the validator's rules with looser local ones.

## 4. Return the result

Standalone request:

- Reply with copyable RU and EN text blocks (plain text, ready to paste into both store consoles).
- Include the character count for each language and the detected release boundary/assumption
  (boundary commit/subject/signal, or explicit `--base`) when relevant.
- Do not generate the release presentation.

Release-audit mode (caller supplied scope and `AUDIT_OUT`):

- Return the validated RU/EN pair (including char counts) and keep `ru.txt`/`en.txt` in
  `$AUDIT_OUT/store-notes`.
- The caller adds `"store_notes": {"ru": "<text>", "en": "<text>", "max_chars": 500}` to
  `presentation-data.json` and handles the presentation slide and manual store-console steps.
  Do not create or edit presentation data or presentation files from this skill.

## Helper tests

The helper unit tests need no Android SDK or emulator:

```bash
python3 -m unittest discover -s .agents/skills/release-notes/tests -v
```
