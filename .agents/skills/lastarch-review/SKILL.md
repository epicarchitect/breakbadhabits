---
name: lastarch-review
description: >-
  Strict Last Arch review of a code diff for Break Bad Habits. Count every new entity's useful
  payload, inspect changed entities and connections, find unnecessary layers, wrappers, proxies,
  mappers, global state and speculative mechanisms, and identify concrete deletions or
  simplifications. Use whenever the user asks for Last Arch, architecture diff review, entity
  payload accounting, "полезная нагрузка", "лишние сущности", "что упростить", "проверь diff по
  AGENTS.md", or a final post-fix architecture self-check, including outside release preparation.
  release-audit also invokes this skill as its distinct Last Arch gate; passing builds, Detekt and
  runtime scenarios do not replace this review.
---

# Last Arch Review

Review the actual delivered diff as an independent reviewer. The project's `AGENTS.md` is the
source of project policy. This skill owns entity-payload accounting and simplification review;
broader navigation, persistence, lifecycle and platform checks belong to their respective reviews.

Review only. Do not edit app code, tooling, policy or tests as a side effect of this skill.

## When invoked by release-audit

The caller's release relevance filter is part of this review's scope:
- Current Detekt configuration/custom rules and deliberate rule changes are accepted project policy;
  never issue findings or decisions about changing, restoring, enabling or disabling them.
- Missing tests and test infrastructure are not violations.
- Exclude IDE-only `@Preview` functions, `PreviewTheme`, preview fixtures and preview-only wrappers
  from the entity ledger and violations. Count them only in a standalone review when the user asks
  about developer previews. Widget-picker preview resources remain production resources.
- Explicit product-intent comments in source/resources are accepted decisions. Do not reopen them
  when implementation matches; review only concrete contradictions or production defects.
Apply these exclusions to entity counts, violation counts and the final status so forbidden findings
cannot block the release verdict.

## Scope and evidence

1. Read `AGENTS.md`, `git status --short`, the complete diff and every new or renamed file. Include
   tests, build/manifest changes and custom rules. Do not review a remembered or partial diff.
2. Use the range explicitly supplied by the user or caller. `release-audit` supplies its detected
   release scope plus working-tree changes. For a standalone working-tree review, inspect staged,
   unstaged and untracked files. If no reviewable change exists, report that fact and finish with
   `UNVERIFIED`; do not invent a base.
3. Separate in-scope defects from pre-existing architecture. An existing entity is in scope when
   the diff changes its declaration or body, its production call sites, its state/result types or
   its dedicated tests. Report other pre-existing context without expanding the requested change
   into a repository-wide cleanup.
4. Require a concrete current `AGENTS.md` violation or unnecessary cost with a direct alternative.
   Do not turn hypothetical races, unreachable platform quirks, naming preferences or generic best
   practices into findings.
5. Prove every factual premise before writing it down. Treat as unproven until checked across the
   whole repository: "unused", "ignored", "no consumer", "duplicate", "cannot happen",
   "hypothetical", "leftover". List the production call sites, every platform implementation of the
   interface (common/Android/iOS), suspend/async timing and lifecycle/ordering. A claim that a
   result is ignored must account for the waiting or serialization that call provides and for other
   implementations of the same contract. Missing proof means no violation: report an open question
   or `UNVERIFIED` instead.
6. For every proposed simplification, prove that the direct alternative preserves observable
   behavior, ordering, waiting/suspend timing, cancellation, threading/locking and platform contract
   parity. If the alternative removes awaiting or serialization, changes when state updates, or
   diverges from another platform implementation of the same contract, it is not an equivalent
   simplification and must not be a violation.

## Review workflow

### 1. Count every new entity

An entity is a class, interface, function, object, module or file. For each one, record its name,
`file:line`, numeric useful payload and the concrete decisions behind that number.

Payload consists of conditions, branches, calculations, transformations, checks and effects. A call
to another entity adds zero. A number without the list of decisions is not evidence. If there are no
new entities, write `New entities: 0` explicitly.

For an entity that forms a named structural part of a larger whole and owns that part's content or
responsibility, defining the part's own fields, literals, resources, layout or rules is its useful
work even when it has no branches; a call to another entity still adds zero. Record those
own-content responsibilities in the ledger: such a structural part is not a zero-payload forwarder
(see Structural parts).

Count every declared function separately, including member functions. A class, interface or object
never absorbs its members into one total: list the container and each new member individually, even
when a forwarding member has payload 0. Do not hide declarations behind a file-level total.

List decisions first and derive the number from that list. Use the same granularity for equivalent
expression and block forms: count transformations, explicit checks and branches/defaults
consistently rather than changing the total because one uses a helper such as `ifEmpty` and another
uses `if`.

Apply the same payload accounting to every in-scope existing function. Keep it out of the `New
entities` count, but list its decisions in the simplification analysis. A refactor that touches an
old helper, its callers or its dedicated tests must reconsider whether the helper should exist;
do not exempt it merely because it predates the diff.

### 2. Inspect changed entities and connections

Look for added global state, callbacks, interface methods, configuration sources, indirection,
dependencies and behavior outside the requested change. Treat a mechanical rename across many files
as a large behavioral-review surface even when tests pass.

Check diff hygiene:
- the change is focused and does not include unrelated formatting or refactoring risk;
- state logic lives near usage, and business rules remain verifiable through existing boundaries;
  do not demand new test seams or report missing test coverage. Tests can establish confidence in
  behavior, but test coverage and a passing suite do not justify an entity's existence;
- replacements delete or simplify the entities they make obsolete;
- no copied UI models, redundant aliases, wrappers, mappers, layers or packages appear by habit.

### 3. Compare with the most direct solution

For every new abstraction, in-scope existing helper or extra branch, compare it with using the
existing call, field, value or error boundary directly. Small duplication is cheaper than a proxy or
framework. Ask what can be deleted or simplified, and name the direct alternative rather than
prescribing another layer.

### Trivial helpers and tests

Do not confuse confidence in behavior with justification for structure. Tests, test count, boundary
cases and passing CI add zero useful payload and are not production dependents. Never excuse a
helper because it has dedicated tests or because inlining it would make those tests unnecessary.

For a function whose complete behavior is one direct expression or predicate, including length,
bound and boolean checks, compare the helper and its result/error machinery with the expression at
each call site. Write the actual direct replacement for every production call site, simplifying
arguments specialized there: for example, a point range `value..value` reduces to `now < value`.
Listing the helper body, naming call sites or stating the consumer count is not this comparison.
One production consumer without frequent independent change is a finding even when the helper has
thorough tests. Multiple production consumers are evidence for sharing, not an automatic exemption:
retaining the helper needs a shared policy whose consumers benefit from changing together. If the
direct expression is equally clear and small duplication is cheaper, recommend inlining it. Test
calls never affect this consumer count.

Review the whole simplification, not just the function body. A one-case error type, mutable error
fields and their reset assignments, a display wrapper or helper-only tests may all become obsolete.
Group removals caused by the same unnecessary helper into one finding. Do not demand replacement
tests for the same direct language expression; behavior tests can still be valuable at a real
consumer boundary, but they do not justify keeping the helper.

### Structural parts

An entity that owns a named part of a larger whole (a section, block, step or component of a
parent entity) is a structural part, not a proxy or alias, when it defines that part's own content
or responsibility — its own data, fields, literals, resources, layout, rules or slots — and
follows the existing decomposition of the surrounding code. Keep it separate even with one call
site and no branches; do not recommend inlining it into its parent or deleting it just to reduce the
entity count. Local structuring keeps each part responsible for its own content and localizes edits
to one place; inlining the parent's parts mixes their responsibilities in one body.

The exception is local structural decomposition, not a blanket rule for helpers: an entity remains
a proxy/forwarder when it adds no own content or responsibility — it forwards already-produced
data, arguments or callbacks to another entity, renames a call, or adapts parameters without own
content, rule or decision.

Stop signals requiring a finding or simplification:
- a new interface with one implementation and no second consumer;
- a proxy/forwarder with payload <= 1 unless frequent change or many dependents justify it; a named
  structural part owning its own content, rules or layout is not a proxy (see Structural parts);
- an in-scope existing predicate or validator reduced to one trivial expression with one production
  consumer, regardless of its tests;
- mutable error/validity state copied from current input and reset in input handlers when the UI can
  derive it directly;
- a one-to-one mapper/model copy, a pass-through wrapper without its own content or decisions, or a
  repeated invariant check already guaranteed by a type or branch;
- a public helper introduced only for a test;
- an arbitrary limit, delay or timeout without a product or measured reason;
- optimization without a measured problem;
- new synchronization, atomics, locks, retries, timers or wrap-around handling only when proven
  unnecessary: name the concrete call path proving no concurrent or awaiting consumer, state that
  the alternative keeps ordering, waiting and platform contract parity, and account for every
  platform implementation of the contract. Synchronization that serializes a user flow, awaits a
  user result or keeps a shared suspend/async contract is not a violation;
- out-of-model hardening code (platform workarounds, extra state or guards against privileged
  access, forensics or app-private residual bytes) with no reachable in-model failure; the direct
  behavior is simpler and the extra protection should be removed or not added;
- a parallel source of truth or runtime metadata channel when an existing build/config value can be
  passed directly;
- an incidental manifest metadata change, global API/interface change or repository-wide rename;
- in a standalone review only, a Detekt change that hides a current warning through baselines,
  suppressions or catch-variable renaming; in `release-audit`, apply the caller's fixed-policy filter
  and do not report rule-policy changes;
- extra or duplicate `catch` branches and narrowed exception types that change existing failure
  behavior. Preserve broad `Exception` fallbacks at untrusted-input, backup/file-picker, date/time,
  platform, UI-action and receiver boundaries unless a proven contract and behavior test justify the
  change; keep cancellation propagation.

### 4. Report violations independently

Give each violation a stable id (`LA-1`, `LA-2`, ... unless the caller supplies ids), `file:line`,
evidence, unnecessary cost and the smallest direct alternative. Keep one finding about one defect or
policy. In `release-audit`, every confirmed Last Arch violation is Major or higher and keeps its id
in `findings`; runtime success does not downgrade it to a Nit.

Each violation must state the proof performed: production call sites checked, every platform
implementation of the contract, and why the direct alternative preserves observable behavior,
ordering, waiting/serialization and platform parity. A violation based on "ignored", "unused" or
"hypothetical" without that proof is invalid; drop it or report the open question as `UNVERIFIED`.

A Last Arch finding does not authorize an equally large cleanup. Explicit product-intent comments
are already decisions; accept matching behavior. Unresolved product intent and public-contract
questions require an explicit decision. Detekt policy questions are excluded from `release-audit`.

## Output contract

Return this structure in the final response and, when `release-audit` supplies `AUDIT_OUT`, write the
same content to `$AUDIT_OUT/reports/last-arch.txt`. A read-only delegated reviewer only returns the
content; in that form the main agent persists the report.

```text
Scope: <exact commits/range and working-tree files reviewed>
New entities: <count>
- <name> | <file:line> | payload <N> | <concrete decisions>
Changed entities and connections:
- <entity, added connection or behavior; explicitly state if none>
Removed or simplified entities:
- <entity and simplification; explicitly state if none>
Violations: <count>
- <LA-id> | <file:line> | <evidence, cost and proof checked: call sites, platform implementations> | <direct alternative preserving behavior/timing/serialization>
Not checked or assumptions:
- <specific limitation, if any>
PASS|FAIL|UNVERIFIED|FLAKY
```

Use `FAIL` for confirmed in-scope violations, `PASS` when the complete scope was reviewed without
violations, and `UNVERIFIED` when the available diff or evidence is incomplete. The final line must
contain only the status. In `release-audit`, this status must match the `Last Arch` row in `checks`,
whose details include the new-entity and violation counts.
