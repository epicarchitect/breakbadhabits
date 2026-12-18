#!/usr/bin/env python3
"""Build a self-contained HTML presentation about release changes and test cases.

Usage:
    build_presentation.py <presentation-data.json> --screens-dir <dir>
        --evidence <evidence.json> --out <presentation.html>

Input schema: see assets/presentation-data.example.json and assets/evidence.example.json.
Screenshots are embedded as base64 data URIs, so the output is one portable HTML file.
The generator also writes fix-plan.md beside the input data for explicit execution in a new session.
"""
import argparse
import base64
import html
import json
import os
import re
import sys

sys.path.insert(0, os.path.abspath(os.path.join(
    os.path.dirname(__file__), "..", "..", "release-notes", "scripts"
)))

from store_notes_check import validate_pair

RESULTS = {"PASS", "FAIL", "UNVERIFIED", "FLAKY"}
COVERAGE_STATUSES = {"COVERED", "N/A", "UNVERIFIED"}
VERDICTS = {"BLOCKED", "READY WITH RISKS", "READY"}
SEVERITIES = {"Blocker", "Critical", "Major", "Minor", "Nit"}
EXECUTIONS = {"fix", "decision", "tooling", "optional"}
PROTECTED_FIX_DIRECTORIES = (
    ".agents/",
    ".git/",
    "build/release-audit/",
    "config/detekt/",
    "detekt-rules-custom/",
)
PROTECTED_FIX_FILE_NAMES = {
    "agents.md",
    "google-services.json",
    "local.properties",
    "secrets.properties",
}
EXECUTION_LABELS = {
    "fix": "Исправление",
    "decision": "Решение пользователя",
    "tooling": "Инструменты аудита",
    "optional": "Необязательно",
}
EXECUTION_ACTION_LABELS = {
    "fix": "Что сделать",
    "decision": "Что решить",
    "tooling": "Что обновить отдельно",
    "optional": "Возможное направление",
}
KIND_LABELS = {
    "feature": "Новая возможность",
    "fix": "Исправление",
    "improvement": "Улучшение",
    "behavior": "Изменение поведения",
    "refactor": "Рефакторинг",
}
VERDICT_LABELS = {
    "BLOCKED": "Выпускать рано",
    "READY WITH RISKS": "Можно выпускать с оговорками",
    "READY": "Можно выпускать",
}
RESULT_LABELS = {
    "PASS": "Работает",
    "FAIL": "Есть проблема",
    "UNVERIFIED": "Не проверено",
    "FLAKY": "Нестабильно",
}
SEVERITY_LABELS = {
    "Blocker": "Блокер",
    "Critical": "Критично",
    "Major": "Серьёзно",
    "Minor": "Мелко",
    "Nit": "Необязательно",
}
CHECK_RESULT_LABELS = {
    "PASS": "Пройдено",
    "FAIL": "Есть проблемы",
    "UNVERIFIED": "Не проверено",
    "FLAKY": "Нестабильно",
}
STATUS_LABELS = {
    "open": "Открыто",
    "fixed": "Исправлено",
    "verified-fixed": "Исправлено и проверено",
}
RAW_ARTIFACT_RE = re.compile(
    r"(?i)(?:^|[\s(,;])(?:logs|reports|flows|maestro)/|"
    r"\.db\b|\.png\b|logcat|leakcanary"
)
MIME_TYPES = {
    ".png": "image/png",
    ".jpg": "image/jpeg",
    ".jpeg": "image/jpeg",
    ".webp": "image/webp",
}


def human_text(value, context):
    if not isinstance(value, str):
        die("%s: expected human-readable string" % context)
    text = value.strip()
    if not text:
        die("%s: must not be empty" % context)
    if RAW_ARTIFACT_RE.search(text):
        die(
            "%s: presentation text must be human-readable; remove raw log/report/db/file "
            "references (got %r)" % (context, text[:140])
        )
    return text


def die(message):
    sys.stderr.write("ERROR: %s\n" % message)
    sys.exit(2)


def esc(value):
    return html.escape(str(value), quote=True)


def require(mapping, key, context):
    if not isinstance(mapping, dict) or key not in mapping:
        die("%s: missing required field '%s'" % (context, key))
    value = mapping[key]
    if isinstance(value, str) and not value.strip():
        die("%s: field '%s' must not be empty" % (context, key))
    return value


def as_list(value, context):
    if value is None:
        return []
    if isinstance(value, str):
        return [value]
    if not isinstance(value, list):
        die("%s: expected string or list, got %s" % (context, type(value).__name__))
    result = []
    for index, item in enumerate(value):
        if not isinstance(item, str):
            die("%s[%d]: expected string" % (context, index))
        if item.strip():
            result.append(item)
    return result


def bullet_list(value, context):
    items = as_list(value, context)
    if not items:
        die("%s: must not be empty" % context)
    return '<ul class="bullets">%s</ul>' % "".join(
        "<li>%s</li>" % esc(item) for item in items
    )


def evidence_artifacts(entry, key, audit_out, context):
    values = as_list(entry.get(key), context + "." + key)
    if not values:
        die("%s.%s: at least one internal artifact is required" % (context, key))
    root = os.path.realpath(audit_out)
    for value in values:
        if os.path.isabs(value):
            die("%s.%s: artifact paths must be relative to the audit directory" % (context, key))
        path = os.path.realpath(os.path.join(root, value))
        if os.path.commonpath([root, path]) != root or not os.path.isfile(path):
            die("%s.%s: artifact not found inside audit directory: %s" % (
                context, key, value))


def validate_case_evidence(case_id, result, evidence_cases, audit_out):
    if result == "UNVERIFIED":
        if case_id in evidence_cases:
            die("evidence.cases[%s]: UNVERIFIED case must not claim evidence" % case_id)
        return
    context = "evidence.cases[%s]" % case_id
    entry = evidence_cases.get(case_id)
    if not isinstance(entry, dict):
        die("%s: executed case requires an evidence entry" % context)
    evidence_artifacts(entry, "artifacts", audit_out, context)
    as_list(entry.get("commands"), context + ".commands")
    if result == "FLAKY":
        evidence_artifacts(entry, "rerun_artifacts", audit_out, context)


def validate_coverage(coverage, changes, case_results, case_changes):
    if not isinstance(coverage, list) or not coverage:
        die("evidence.coverage: expected a non-empty list")
    change_names = {change["title"] for change in changes}
    if len(change_names) != len(changes):
        die("changes: change titles must be unique for coverage mapping")
    covered_changes = set()
    for index, item in enumerate(coverage):
        context = "evidence.coverage[%d]" % index
        if not isinstance(item, dict):
            die("%s: expected object" % context)
        change = require(item, "change", context)
        dimension = require(item, "dimension", context)
        if not isinstance(change, str) or change not in change_names:
            die("%s.change: unknown or non-string change %s" % (context, change))
        if not isinstance(dimension, str) or not dimension.strip():
            die("%s.dimension: must not be empty" % context)
        covered_changes.add(change)
        status = require(item, "status", context)
        if not isinstance(status, str) or status not in COVERAGE_STATUSES:
            die("%s.status: expected one of %s" % (context, sorted(COVERAGE_STATUSES)))
        cases = as_list(item.get("cases"), context + ".cases")
        if status == "COVERED":
            if not cases:
                die("%s.cases: COVERED requires case ids" % context)
            for case_id in cases:
                if case_id not in case_results:
                    die("%s.cases: unknown case id %s" % (context, case_id))
                if case_results[case_id] == "UNVERIFIED":
                    die("%s.cases: COVERED cannot reference UNVERIFIED case %s" % (
                        context, case_id))
                if case_changes[case_id] != change:
                    die("%s.cases: case %s belongs to change %s" % (
                        context, case_id, case_changes[case_id]))
        else:
            if cases:
                die("%s.cases: %s row must use reason instead of case ids" % (context, status))
            reason = require(item, "reason", context)
            if not isinstance(reason, str) or not reason.strip():
                die("%s.reason: must not be empty" % context)
    missing = change_names - covered_changes
    if missing:
        die("evidence.coverage: changes have no coverage rows: %s" % ", ".join(sorted(missing)))


def validate_failure_links(changes, findings, checks):
    open_findings = [finding for finding in findings if finding["status"] == "open"]
    case_owners = [
        finding for finding in open_findings if finding["execution"] in {"fix", "decision"}
    ]
    linked_cases = {
        case_id for finding in case_owners for case_id in finding["case_ids"]
    }
    for change in changes:
        for case in change["cases"]:
            if case["result"] in {"FAIL", "FLAKY"} and case["id"] not in linked_cases:
                die("changes: failed/flaky case %s requires a linked fix/decision finding" % case["id"])
    check_owners = [
        finding for finding in open_findings
        if finding["execution"] in {"fix", "decision", "tooling"}
    ]
    linked_checks = {
        name for finding in check_owners for name in finding["check_names"]
    }
    for check in checks:
        if check["result"] in {"FAIL", "FLAKY"} and check["name"] not in linked_checks:
            die("checks: failed/flaky check %s requires a linked fix/decision/tooling finding" % (
                check["name"]
            ))


def validate_verdict(data, changes, findings, checks):
    verdict = data["verdict"]
    open_severities = {
        finding["severity"] for finding in findings if finding["status"] == "open"
    }
    failed_checks = any(check["result"] == "FAIL" for check in checks)
    if verdict == "BLOCKED" and not open_severities and not failed_checks:
        die("root.verdict: BLOCKED requires at least one open finding or failed check")
    if verdict != "BLOCKED" and (
        open_severities.intersection({"Blocker", "Critical"}) or failed_checks
    ):
        die("root.verdict: open Blocker/Critical findings or failed checks require BLOCKED")
    if verdict == "READY":
        if open_severities.intersection({"Blocker", "Critical", "Major"}):
            die("root.verdict: READY is incompatible with open Major+ findings")
        last_arch = next(check for check in checks if check["name"] == "Last Arch")
        if last_arch["result"] != "PASS":
            die("root.verdict: READY requires Last Arch to PASS")
        incomplete = [
            case["id"]
            for change in changes
            for case in change["cases"]
            if case["result"] != "PASS"
        ]
        if incomplete:
            die("root.verdict: READY requires every changed case to pass; incomplete: %s" % (
                ", ".join(incomplete)))


class ImageStore:
    def __init__(self, screens_dir):
        self.screens_dir = screens_dir
        self.cache = {}
        self.uris = []

    def resolve(self, item, context):
        if isinstance(item, dict):
            file_name = require(item, "file", context)
            caption = human_text(require(item, "caption", context), context + ".caption")
        else:
            die(
                "%s: screenshot must be an object with file and human-readable caption"
                % context
            )
        path = file_name if os.path.isabs(file_name) else os.path.join(self.screens_dir, file_name)
        path = os.path.abspath(path)
        if not os.path.isfile(path):
            die("%s: screenshot file not found: %s" % (context, path))
        return path, caption

    def paths(self, items, context):
        if items is None:
            return set()
        if not isinstance(items, list):
            die("%s: screenshots must be a list" % context)
        result = set()
        for index, item in enumerate(items):
            path, _ = self.resolve(item, "%s[%d]" % (context, index))
            result.add(path)
        return result

    def image_id(self, path, context):
        if path in self.cache:
            return self.cache[path]
        ext = os.path.splitext(path)[1].lower()
        mime = MIME_TYPES.get(ext)
        if not mime:
            die("%s: unsupported screenshot format %r (use png/jpg/jpeg/webp)" % (context, ext))
        with open(path, "rb") as handle:
            payload = base64.b64encode(handle.read()).decode("ascii")
        index = len(self.uris)
        self.uris.append("data:%s;base64,%s" % (mime, payload))
        self.cache[path] = index
        return index

    def shot_button(self, item, context):
        path, caption = self.resolve(item, context)
        image_id = self.image_id(path, context)
        return (
            '<button type="button" class="shot" data-caption="%s" title="Нажмите, чтобы увеличить">'
            '<img data-img="%d" alt="%s" loading="lazy">'
            '<span class="shot-cap">%s</span></button>'
            % (esc(caption), image_id, esc(caption), esc(caption))
        )

    def shots(self, items, context):
        if items is None:
            return []
        if not isinstance(items, list):
            die("%s: screenshots must be a list" % context)
        rendered = []
        for index, item in enumerate(items):
            rendered.append(self.shot_button(item, "%s[%d]" % (context, index)))
        return rendered


def validate_and_prepare(data, images, evidence, audit_out):
    if not isinstance(data, dict):
        die("root: expected JSON object")
    if not isinstance(evidence, dict) or not isinstance(evidence.get("cases"), dict):
        die("evidence: expected object with a cases object")
    evidence_cases = evidence["cases"]
    app = human_text(require(data, "app", "root"), "app")
    version = human_text(require(data, "version", "root"), "version")
    commit = human_text(require(data, "commit", "root"), "commit")
    base = human_text(require(data, "base", "root"), "base")
    date = human_text(require(data, "date", "root"), "date")
    verdict = require(data, "verdict", "root")
    if verdict not in VERDICTS:
        die("root.verdict: expected one of %s" % sorted(VERDICTS))
    summary = human_text(require(data, "summary", "root"), "summary")
    changes_raw = require(data, "changes", "root")
    if not isinstance(changes_raw, list):
        die("root.changes: expected list")
    if not changes_raw:
        die("root.changes: at least one changed area is required for the changes presentation")

    changes = []
    seen_case_ids = set()
    case_results = {}
    case_changes = {}
    total_cases = 0
    for change_index, raw in enumerate(changes_raw):
        context = "changes[%d]" % change_index
        if not isinstance(raw, dict):
            die("%s: expected object" % context)
        title = human_text(require(raw, "title", context), context + ".title")
        what_changed = human_text(require(raw, "what_changed", context), context + ".what_changed")
        how_it_works = [
            human_text(item, context + ".how_it_works[%d]" % index)
            for index, item in enumerate(
                as_list(require(raw, "how_it_works", context), context + ".how_it_works")
            )
        ]
        if not how_it_works:
            die("%s.how_it_works: must not be empty" % context)
        why = raw.get("why", "")
        if why:
            why = human_text(why, context + ".why")
        kind = raw.get("kind", "behavior")
        if kind not in KIND_LABELS:
            die("%s.kind: expected one of %s" % (context, sorted(KIND_LABELS)))
        technical = as_list(raw.get("technical"), context + ".technical")
        change_screens = images.shots(raw.get("screens"), context + ".screens")
        shot_files = images.paths(raw.get("screens"), context + ".screens")
        cases_raw = require(raw, "cases", context)
        if not isinstance(cases_raw, list) or not cases_raw:
            die("%s.cases: at least one case is required" % context)
        cases = []
        for case_index, case_raw in enumerate(cases_raw):
            case_context = "%s.cases[%d]" % (context, case_index)
            if not isinstance(case_raw, dict):
                die("%s: expected object" % case_context)
            case_title = human_text(require(case_raw, "title", case_context), case_context + ".title")
            result = require(case_raw, "result", case_context)
            if result not in RESULTS:
                die("%s.result: expected one of %s" % (case_context, sorted(RESULTS)))
            expected = human_text(require(case_raw, "expected", case_context), case_context + ".expected")
            actual = human_text(require(case_raw, "actual", case_context), case_context + ".actual")
            device = case_raw.get("device", "")
            if device:
                device = human_text(device, case_context + ".device")
            steps = [
                human_text(item, case_context + ".steps[%d]" % index)
                for index, item in enumerate(as_list(case_raw.get("steps"), case_context + ".steps"))
            ]
            case_screens = images.shots(case_raw.get("screenshots"), case_context + ".screenshots")
            shot_files.update(images.paths(case_raw.get("screenshots"), case_context + ".screenshots"))
            case_id = human_text(require(case_raw, "id", case_context), case_context + ".id")
            if case_id in seen_case_ids:
                die("%s.id: duplicate case id %s" % (case_context, case_id))
            seen_case_ids.add(case_id)
            case_results[case_id] = result
            case_changes[case_id] = title
            validate_case_evidence(case_id, result, evidence_cases, audit_out)
            cases.append({
                "id": case_id,
                "title": case_title,
                "result": result,
                "device": device,
                "steps": steps,
                "expected": expected,
                "actual": actual,
                "screens": case_screens,
            })
            total_cases += 1
        changes.append({
            "index": change_index + 1,
            "title": title,
            "why": why,
            "what_changed": what_changed,
            "how_it_works": how_it_works,
            "kind": kind,
            "technical": technical,
            "screens": change_screens,
            "shot_count": len(shot_files),
            "cases": cases,
        })
    stale_evidence = set(evidence_cases) - seen_case_ids
    if stale_evidence:
        die("evidence.cases: entries do not match presentation cases: %s" % (
            ", ".join(sorted(stale_evidence))))
    validate_coverage(evidence.get("coverage"), changes, case_results, case_changes)

    findings = []
    finding_ids = set()
    findings_raw = require(data, "findings", "root")
    if not isinstance(findings_raw, list):
        die("root.findings: expected list")
    for index, raw in enumerate(findings_raw):
        context = "findings[%d]" % index
        if not isinstance(raw, dict):
            die("%s: expected object" % context)
        severity = require(raw, "severity", context)
        if severity not in SEVERITIES:
            die("%s.severity: expected one of %s" % (context, sorted(SEVERITIES)))
        area = raw.get("area", "")
        human_text(area, context + ".area") if area else None
        where = raw.get("where", "")
        if where:
            where = human_text(where, context + ".where")
        status = raw.get("status", "open")
        if status not in STATUS_LABELS:
            die("%s.status: expected one of %s" % (context, sorted(STATUS_LABELS)))
        finding_id = str(raw.get("id") or "F%d" % (index + 1))
        if finding_id in finding_ids:
            die("%s.id: duplicate finding id %s" % (context, finding_id))
        finding_ids.add(finding_id)
        execution = require(raw, "execution", context)
        if execution not in EXECUTIONS:
            die("%s.execution: expected one of %s" % (context, sorted(EXECUTIONS)))
        raw_allowed_paths = raw.get("allowed_paths", [])
        if execution == "fix":
            raw_allowed_paths = require(raw, "allowed_paths", context)
        if not isinstance(raw_allowed_paths, list):
            die("%s.allowed_paths: expected list" % context)
        if execution != "fix" and raw_allowed_paths:
            die("%s.allowed_paths: allowed only for executable fix findings" % context)
        allowed_paths = []
        for path in as_list(raw_allowed_paths, context + ".allowed_paths"):
            normalized = os.path.normpath(path)
            folded = normalized.casefold()
            basename = os.path.basename(folded)
            protected = (
                basename in PROTECTED_FIX_FILE_NAMES
                or basename.startswith(".env")
                or folded.endswith((".jks", ".keystore"))
                or any(
                    folded == directory.rstrip("/") or folded.startswith(directory)
                    for directory in PROTECTED_FIX_DIRECTORIES
                )
            )
            if os.path.isabs(normalized):
                die("%s.allowed_paths: paths must be workspace-relative" % context)
            if protected or normalized == "." or normalized == ".." or normalized.startswith("../"):
                die("%s.allowed_paths: unsafe or protected path %s" % (context, path))
            allowed_paths.append(normalized)
        if execution == "fix" and not allowed_paths:
            die("%s.allowed_paths: executable finding needs at least one allowed path" % context)
        non_goals = as_list(raw.get("non_goals"), context + ".non_goals")
        test = human_text(require(raw, "test", context), context + ".test")
        raw_case_ids = require(raw, "case_ids", context)
        if not isinstance(raw_case_ids, list):
            die("%s.case_ids: expected list" % context)
        case_ids = as_list(raw_case_ids, context + ".case_ids")
        for case_id in case_ids:
            if case_id not in case_results:
                die("%s.case_ids: unknown case id %s" % (context, case_id))
        raw_check_names = require(raw, "check_names", context)
        if not isinstance(raw_check_names, list):
            die("%s.check_names: expected list" % context)
        check_names = as_list(raw_check_names, context + ".check_names")
        findings.append({
            "id": finding_id,
            "severity": severity,
            "area": area,
            "title": human_text(require(raw, "title", context), context + ".title"),
            "impact": human_text(require(raw, "impact", context), context + ".impact"),
            "execution": execution,
            "fix": human_text(require(raw, "fix", context), context + ".fix"),
            "allowed_paths": allowed_paths,
            "non_goals": non_goals,
            "where": where,
            "status": status,
            "test": test,
            "case_ids": case_ids,
            "check_names": check_names,
        })

    checks = []
    seen_check_names = set()
    checks_raw = require(data, "checks", "root")
    if not isinstance(checks_raw, list):
        die("root.checks: expected list")
    for index, raw in enumerate(checks_raw):
        context = "checks[%d]" % index
        if not isinstance(raw, dict):
            die("%s: expected object" % context)
        details_raw = raw.get("details", "")
        result = require(raw, "result", context)
        if result not in RESULTS:
            die("%s.result: expected one of %s" % (context, sorted(RESULTS)))
        name = human_text(require(raw, "name", context), context + ".name")
        if name in seen_check_names:
            die("%s.name: duplicate check name %s" % (context, name))
        seen_check_names.add(name)
        details = human_text(details_raw, context + ".details") if details_raw else ""
        if name == "Last Arch" and (
            not details
            or "сущност" not in details.casefold()
            or "наруш" not in details.casefold()
            or re.search(r"\d", details) is None
        ):
            die("checks: Last Arch requires entity/violation counts in details")
        checks.append({
            "name": name,
            "result": result,
            "details": details,
        })
    if "Last Arch" not in seen_check_names:
        die("checks: missing required Last Arch row")
    last_arch_report = os.path.join(audit_out, "reports", "last-arch.txt")
    if not os.path.isfile(last_arch_report):
        die("reports/last-arch.txt: missing or empty Last Arch report")
    with open(last_arch_report, encoding="utf-8") as handle:
        report_lines = [line.strip() for line in handle if line.strip()]
    if not report_lines:
        die("reports/last-arch.txt: missing or empty Last Arch report")
    if len(report_lines) < 2:
        die("reports/last-arch.txt: missing or incomplete Last Arch report")
    report_result = report_lines[-1]
    if report_result not in RESULTS:
        die("reports/last-arch.txt: final line must be PASS/FAIL/UNVERIFIED/FLAKY")
    check_result = next(check for check in checks if check["name"] == "Last Arch")["result"]
    if report_result != check_result:
        die("reports/last-arch.txt: result does not match the Last Arch check")
    for finding in findings:
        for check_name in finding["check_names"]:
            if check_name not in seen_check_names:
                die("findings[%s].check_names: unknown check %s" % (finding["id"], check_name))
    validate_failure_links(changes, findings, checks)

    raw_notes = require(data, "store_notes", "root")
    if not isinstance(raw_notes, dict):
        die("store_notes: expected object with ru/en strings")
    max_chars = raw_notes.get("max_chars", 500)
    if not isinstance(max_chars, int) or max_chars <= 0:
        die("store_notes.max_chars: expected positive integer")
    ru = require(raw_notes, "ru", "store_notes").strip()
    en = require(raw_notes, "en", "store_notes").strip()
    notes_result = validate_pair(ru, en, max_chars)
    if notes_result["errors"]:
        die("store_notes: %s" % "; ".join(notes_result["errors"]))
    store_notes = {"ru": ru, "en": en, "max_chars": max_chars}
    validate_verdict(data, changes, findings, checks)
    unverified = [
        human_text(item, "unverified[%d]" % index)
        for index, item in enumerate(as_list(require(data, "unverified", "root"), "unverified"))
    ]
    manual_steps = [
        human_text(item, "manual_steps[%d]" % index)
        for index, item in enumerate(as_list(require(data, "manual_steps", "root"), "manual_steps"))
    ]
    unverified_count = len(unverified) + sum(
        case["result"] == "UNVERIFIED" for change in changes for case in change["cases"]
    )
    fix_plan_path = os.path.join(audit_out, "fix-plan.md")

    return {
        "app": app,
        "version": version,
        "commit": commit,
        "base": base,
        "date": date,
        "verdict": verdict,
        "summary": summary,
        "changes": changes,
        "findings": findings,
        "checks": checks,
        "unverified": unverified,
        "manual_steps": manual_steps,
        "unverified_count": unverified_count,
        "store_notes": store_notes,
        "fix_plan_path": fix_plan_path,
        "total_cases": total_cases,
        "unique_shots": len(images.cache),
    }


def counts_html(findings, unverified_count):
    counts = {"Blocker": 0, "Critical": 0, "Major": 0, "Minor": 0, "Nit": 0}
    for finding in findings:
        counts[finding["severity"]] += 1
    items = [
        ("blocker", "Блокер", counts["Blocker"]),
        ("critical", "Критично", counts["Critical"]),
        ("major", "Серьёзно", counts["Major"]),
        ("minor", "Мелко", counts["Minor"]),
        ("nit", "Необязательно", counts["Nit"]),
        ("unverified", "Не проверено", unverified_count),
    ]
    return "".join(
        '<span class="count-pill %s"><b>%d</b>%s</span>' % (css, count, label)
        for css, label, count in items
    )


def chunks(items, size):
    return [items[index:index + size] for index in range(0, len(items), size)]


def top_line(phase):
    return (
        '<div class="topline"><div class="brand"><span class="brand-dot"></span> Проверка перед релизом</div>'
        '<div class="phase-pill">%s</div></div>' % esc(phase)
    )


def slide_cover(data):
    meta_items = []
    if data["version"]:
        meta_items.append("Версия %s" % data["version"])
    if data["commit"]:
        meta_items.append("Коммит %s" % data["commit"])
    if data["base"]:
        meta_items.append("База %s" % data["base"])
    if data["date"]:
        meta_items.append(data["date"])
    meta = "".join('<span class="meta-chip">%s</span>' % esc(item) for item in meta_items)
    verdict_class = "blocked" if data["verdict"] == "BLOCKED" else (
        "risks" if data["verdict"] == "READY WITH RISKS" else "ready"
    )
    return """
<section class="slide cover" data-title="Обложка">
  <div class="slide-inner">
    <div class="hero-badge">Изменения перед релизом · %s</div>
    <h1>Что изменилось<br>и как это работает теперь</h1>
    <p class="lead">%s</p>
    <div class="meta-row">%s</div>
    <div class="cover-bottom">
      <div class="verdict-hero %s"><span>Итог проверки</span><b>%s</b></div>
      <div class="counts">%s</div>
    </div>
    <p class="cover-note">Внутри только затронутые изменения: областей — %d, сценариев — %d, уникальных скриншотов — %d.</p>
  </div>
</section>""" % (
        esc(data["app"]),
        esc(data["summary"]),
        meta,
        verdict_class,
        esc(VERDICT_LABELS[data["verdict"]]),
        counts_html(data["findings"], data["unverified_count"]),
        len(data["changes"]),
        data["total_cases"],
        data["unique_shots"],
    )


def slides_scope(data):
    slides = []
    scope_chunks = chunks(data["changes"], 4)
    for chunk_index, chunk in enumerate(scope_chunks, 1):
        cards = []
        for change in chunk:
            cases = change["cases"]
            passed = sum(1 for case in cases if case["result"] == "PASS")
            failed = sum(1 for case in cases if case["result"] in ("FAIL", "FLAKY"))
            unverified = sum(1 for case in cases if case["result"] == "UNVERIFIED")
            cards.append(
                '<article class="scope-card">'
                '<div class="card-top"><span class="num">%02d</span><span class="tag accent">%s</span></div>'
                '<h3>%s</h3><p>%s</p>'
                '<div class="scope-meta"><span>сценариев: %d</span><span class="ok">работает: %d</span>%s%s<span>скриншотов: %d</span></div>'
                "</article>"
                % (
                    change["index"],
                    esc(KIND_LABELS[change["kind"]]),
                    esc(change["title"]),
                    esc(change["what_changed"]),
                    len(cases),
                    passed,
                    ('<span class="bad">с проблемой: %d</span>' % failed) if failed else "",
                    ('<span>не проверено: %d</span>' % unverified) if unverified else "",
                    change["shot_count"],
                )
            )
        suffix = " (%d/%d)" % (chunk_index, len(scope_chunks)) if len(scope_chunks) > 1 else ""
        slides.append("""
<section class="slide" data-title="Объём изменений%s">
  <div class="slide-inner wide">
    %s
    <p class="kicker">Объём изменений</p>
    <h2>Только то, что затронуто в этом релизе%s</h2>
    <div class="scope-grid">%s</div>
  </div>
</section>""" % (
            esc(suffix),
            top_line("Объём · только изменения"),
            esc(suffix),
            "".join(cards),
        ))
    return slides


def slide_change_overview(data, change):
    why_block = ""
    if change["why"]:
        why_block = '<div class="card flat"><h3>Зачем</h3><p class="body-text">%s</p></div>' % esc(change["why"])
    technical = ""
    if change["technical"]:
        technical = (
            '<details class="ai-details"><summary>Для нейросети</summary><div class="ai-details-body">'
            '<span class="block-label">Где в коде</span><div class="tech-list">%s</div></div></details>'
            % "".join("<code>%s</code>" % esc(item) for item in change["technical"])
        )
    return """
<section class="slide" data-title="%s">
  <div class="slide-inner wide">
    %s
    <p class="kicker">Изменение %d из %d · %s</p>
    <h2>%s</h2>
    <div class="change-grid">
      <div class="change-col">
        %s
        <div class="card flat"><h3>Что изменилось</h3><p class="body-text">%s</p></div>
      </div>
      <div class="change-col">
        <div class="card flat"><h3>Как работает теперь</h3>%s</div>
        %s
      </div>
    </div>
  </div>
</section>""" % (
        esc(change["title"]),
        top_line("Изменение %d / %d · суть" % (change["index"], len(data["changes"]))),
        change["index"],
        len(data["changes"]),
        esc(KIND_LABELS[change["kind"]]),
        esc(change["title"]),
        why_block,
        esc(change["what_changed"]),
        bullet_list(change["how_it_works"], "how_it_works"),
        technical,
    )


def slides_change_gallery(data, change):
    shots = list(change["screens"])
    if not shots:
        return []
    shot_chunks = chunks(shots, 6)
    slides = []
    for chunk_index, chunk in enumerate(shot_chunks, 1):
        dense = " dense" if len(chunk) > 4 else ""
        suffix = " · %d/%d" % (chunk_index, len(shot_chunks)) if len(shot_chunks) > 1 else ""
        slides.append("""
<section class="slide" data-title="%s — скриншоты">
  <div class="slide-inner wide">
    %s
    <p class="kicker">Скриншоты изменения%s</p>
    <h2>%s</h2>
    <div class="gallery gallery-slide%s">%s</div>
  </div>
</section>""" % (
            esc(change["title"]),
            top_line("Изменение %d / %d · скриншоты" % (change["index"], len(data["changes"]))),
            esc(suffix),
            esc(change["title"]),
            dense,
            "".join(chunk),
        ))
    return slides


def case_card(case):
    steps = ""
    if case["steps"]:
        steps = '<div class="case-block"><span class="block-label">Что делали</span><ol class="steps">%s</ol></div>' % (
            "".join("<li>%s</li>" % esc(step) for step in case["steps"])
        )
    device = ""
    if case["device"]:
        device = '<span class="case-device">%s</span>' % esc(case["device"])
    shots = ""
    if case["screens"]:
        shots = '<div class="case-shots">%s</div>' % "".join(case["screens"])
    return """
<article class="case-card">
  <div class="case-head">
    <div><span class="case-id">%s</span><h3>%s</h3></div>
    <span class="result %s">%s</span>
  </div>
  %s
  %s
  <div class="case-block"><span class="block-label">Должно было</span><span class="case-line">%s</span><span class="case-line"><b>Что произошло:</b> %s</span></div>
  %s
</article>""" % (
        esc(case["id"]),
        esc(case["title"]),
        esc(case["result"].lower()),
        esc(RESULT_LABELS[case["result"]]),
        device,
        steps,
        esc(case["expected"]),
        esc(case["actual"]),
        shots,
    )


def slides_cases(data, change):
    case_chunks = chunks(change["cases"], 2)
    slides = []
    for chunk_index, chunk in enumerate(case_chunks, 1):
        suffix = " · сценарии %d/%d" % (chunk_index, len(case_chunks)) if len(case_chunks) > 1 else ""
        slides.append(
            """
<section class="slide" data-title="%s — сценарии">
  <div class="slide-inner wide">
    %s
    <p class="kicker">Проверенные сценарии%s</p>
    <h2>%s</h2>
    <div class="cases-grid">%s</div>
  </div>
</section>""" % (
                esc(change["title"]),
                top_line("Изменение %d / %d%s" % (change["index"], len(data["changes"]), suffix)),
                esc(suffix),
                esc(change["title"]),
                "".join(case_card(case) for case in chunk),
            )
        )
    return slides


def slides_store_notes(data):
    notes = data["store_notes"]
    max_chars = notes["max_chars"]
    return ["""
<section class="slide" data-title="Текст для магазинов">
  <div class="slide-inner wide">
    %s
    <p class="kicker">Текст «Что нового» для магазинов</p>
    <h2>Одинаковый текст для Google Play и RuStore</h2>
    <p class="lead">Одна и та же пара RU/EN — вставляй в оба магазина без изменений. Лимит %d символов на язык (Google Play; RuStore вмещает больше).</p>
    <div class="store-grid">
      <div class="store-card">
        <div class="store-head">
          <span class="store-lang">RU</span>
          <span class="store-count">%d / %d</span>
          <button type="button" class="copy-btn" data-copy="store-note-ru">Скопировать</button>
        </div>
        <pre class="store-note" id="store-note-ru">%s</pre>
      </div>
      <div class="store-card">
        <div class="store-head">
          <span class="store-lang">EN</span>
          <span class="store-count">%d / %d</span>
          <button type="button" class="copy-btn" data-copy="store-note-en">Скопировать</button>
        </div>
        <pre class="store-note" id="store-note-en">%s</pre>
      </div>
    </div>
  </div>
</section>""" % (
        top_line("Текст для магазинов · RU / EN"),
        max_chars,
        len(notes["ru"]), max_chars, esc(notes["ru"]),
        len(notes["en"]), max_chars, esc(notes["en"]),
    )]


def slides_findings(data):
    findings = data["findings"]
    if not findings:
        return ["""
<section class="slide" data-title="Находки">
  <div class="slide-inner">
    %s
    <p class="kicker">Проблемы</p>
    <h2>Проблем не найдено</h2>
    <div class="empty-ok">По изменённым местам открытых проблем нет. Что именно проверено — на следующих слайдах.</div>
  </div>
</section>""" % top_line("Проблемы")]
    slides = []
    finding_chunks = chunks(findings, 2)
    for chunk_index, chunk in enumerate(finding_chunks, 1):
        cards = []
        for finding in chunk:
            area = (
                '<span class="tag">%s</span>' % esc(finding["area"]) if finding["area"] else ""
            )
            where = ""
            if finding["where"]:
                where = (
                    '<details class="ai-details"><summary>Для нейросети</summary>'
                    '<p class="finding-where"><b>Где в коде:</b> <code>%s</code></p></details>'
                    % esc(finding["where"])
                )
            execution = finding["execution"]
            category = '<span class="tag">%s</span>' % esc(EXECUTION_LABELS[execution])
            cards.append(
                '<article class="finding-card sev-%s">'
                '<div class="finding-head"><span class="severity %s">%s</span>'
                '<span class="finding-id">%s</span>%s%s</div>'
                '<h3>%s</h3>'
                '<p class="finding-line"><b>Почему важно:</b> %s</p>'
                '<p class="finding-line"><b>%s:</b> %s</p>%s'
                '<p class="finding-status">Статус: %s</p>'
                "</article>"
                % (
                    esc(finding["severity"].lower()),
                    esc(finding["severity"].lower()),
                    esc(SEVERITY_LABELS[finding["severity"]]),
                    esc(finding["id"]),
                    category,
                    area,
                    esc(finding["title"]),
                    esc(finding["impact"]),
                    esc(EXECUTION_ACTION_LABELS[execution]),
                    esc(finding["fix"]),
                    where,
                    esc(STATUS_LABELS[finding["status"]]),
                )
            )
        suffix = " (%d/%d)" % (chunk_index, len(finding_chunks)) if len(finding_chunks) > 1 else ""
        slides.append(
            """
<section class="slide" data-title="Находки%s">
  <div class="slide-inner wide">
    %s
    <p class="kicker">Проблемы</p>
    <h2>Что найдено%s</h2>
    <div class="findings-grid">%s</div>
  </div>
</section>""" % (
                esc(suffix),
                top_line("Находки · %d" % len(findings)),
                esc(suffix),
                "".join(cards),
            )
        )
    return slides


def slide_checks(data):
    rows = []
    for check in data["checks"]:
        display = CHECK_RESULT_LABELS.get(check["result"], check["result"])
        result_class = check["result"].lower() if check["result"] in RESULTS else "neutral"
        rows.append(
            "<tr><td><strong>%s</strong></td><td>%s</td><td>%s</td></tr>"
            % (
                esc(check["name"]),
                '<span class="result %s">%s</span>' % (
                    esc(result_class), esc(display)
                ),
                esc(check["details"]),
            )
        )
    table = (
        '<div class="table-wrap"><table><thead><tr><th>Проверка</th><th>Итог</th><th>Что это значит</th></tr></thead>'
        '<tbody>%s</tbody></table></div>' % "".join(rows)
    ) if rows else '<div class="empty-note">Проверки не описаны.</div>'
    return """
<section class="slide" data-title="Что проверено">
  <div class="slide-inner wide">
    %s
    <p class="kicker">Доказательная база</p>
    <h2>Что проверено</h2>
    <div class="checks-top"><div class="counts">%s</div></div>
    %s
  </div>
</section>""" % (
        top_line("Проверки"),
        counts_html(data["findings"], data["unverified_count"]),
        table,
    )


def slide_unverified(data):
    items = []
    for item in data["unverified"]:
        items.append('<div class="check-item"><span class="box"></span><span>%s</span></div>' % esc(item))
    for item in data["manual_steps"]:
        items.append('<div class="check-item"><span class="box"></span><span>%s</span></div>' % esc(item))
    if not items:
        return ""
    return """
<section class="slide" data-title="Проверить руками">
  <div class="slide-inner">
    %s
    <p class="kicker">Ограничения</p>
    <h2>Что осталось проверить</h2>
    <p class="lead">Эти пункты не подтверждены автоматически — их нужно закрыть до или сразу после публикации.</p>
    <div class="check-list">%s</div>
  </div>
</section>""" % (top_line("Не проверено"), "".join(items))


def slide_final(data):
    verdict_class = "blocked" if data["verdict"] == "BLOCKED" else (
        "risks" if data["verdict"] == "READY WITH RISKS" else "ready"
    )
    return """
<section class="slide" data-title="Итог">
  <div class="slide-inner">
    %s
    <p class="kicker">Итог</p>
    <h2>Можно ли выпускать</h2>
    <div class="final-verdict %s"><span>Итог проверки</span><b>%s</b></div>
    <p class="lead">%s</p>
    <div class="counts">%s</div>
    <p class="cover-note">Вся информация для решения по релизу — на этой презентации.</p>
  </div>
</section>""" % (
        top_line("Итог"),
        verdict_class,
        esc(VERDICT_LABELS[data["verdict"]]),
        esc(data["summary"]),
        counts_html(data["findings"], data["unverified_count"]),
    )


def build_fix_plan(data):
    lines = [
        "# План исправления после аудита релиза",
        "",
        "Исполнять этот план разрешено только после явной команды пользователя в отдельной сессии.",
        "Чтение файла, анализ или завершение аудита не являются разрешением на изменения.",
        "",
        "## Контекст",
        "",
        "Приложение: %s" % data["app"],
        "Версия: %s" % data["version"],
        "Коммит: %s" % data["commit"],
        "База: %s" % data["base"],
        "Вердикт аудита: %s" % data["verdict"],
        "",
        "## Правила исполнения",
        "",
        "- Сначала прочитай AGENTS.md, `git status --short` и `git diff`; чужие изменения не трогай.",
        "- Исполняй только раздел «Задачи для исполнения». Решения, инструменты и необязательные находки требуют отдельной явной команды.",
        "- Перед каждым исправлением заново подтверди дефект на текущем коде. Если посылка не воспроизводится, задачу не выполняй; сообщи об этом.",
        "- Изменяй только перечисленные в задаче разрешённые пути. Если нужен другой файл или решение пользователя, останови задачу и объясни конфликт.",
        "- `.agents/**`, `build/release-audit/**`, `AGENTS.md`, `config/detekt/**` и `detekt-rules-custom/**` не изменяй. Устаревший инструмент аудита — отдельная tooling-задача.",
        "- Не делай репозиторных переименований, изменений публичных контрактов, Gradle/manifest или восстановления удалённых правил вне явно разрешённого пути и дефекта.",
        "- Не обходи Detekt baseline, подавлениями или переименованием catch-параметра. Сохраняй широкие fallback-перехваты и прежнее поведение ошибок; не сужай и не дублируй catch ради зелёной проверки.",
        "- Не добавляй atomics, синхронизацию, таймеры, retry, новые catch, произвольные лимиты или публичные функции ради теста и почти недостижимых случаев.",
        "- Используй существующие источники истины и самое прямое исправление. Не создавай параллельный manifest/build/config канал или новую сущность без самостоятельных решений.",
        "- Добавь указанный регрессионный тест внутри разрешённых путей и запусти его. После исправлений запусти `./gradlew check` и связанные runtime-сценарии.",
        "- Не меняй старые артефакты аудита, не публикуй приложение и не делай git-операции без прямой просьбы.",
        "- Не запускай полный `release-audit`: пользователь сделает это вручную после проверки исправлений.",
        "",
        "## Задачи для исполнения",
        "",
    ]
    open_findings = [
        finding for finding in data["findings"]
        if finding["status"] == "open" and finding["execution"] == "fix"
    ]
    case_lookup = {
        case["id"]: case
        for change in data["changes"]
        for case in change["cases"]
    }
    if not open_findings:
        lines.append("Автоматически исполняемых исправлений нет. Ничего не изменяй.")
    for finding in open_findings:
        lines.extend([
            "### %s · %s · %s" % (finding["id"], finding["severity"], finding["title"]),
            "",
            "Почему важно: %s" % finding["impact"],
            "Область: %s" % finding["area"],
            "Что исправить: %s" % finding["fix"],
            "Разрешённые пути: %s" % ", ".join(
                "`%s`" % path for path in finding["allowed_paths"]
            ),
            "Регрессионный тест: %s" % finding["test"],
        ])
        if finding["non_goals"]:
            lines.append("Не менять / не делать:")
            for non_goal in finding["non_goals"]:
                lines.append("- %s" % non_goal)
        if finding["where"]:
            lines.append("Где в коде: %s" % finding["where"])
        if finding["case_ids"]:
            lines.append("Сценарии для повторной проверки:")
            for case_id in finding["case_ids"]:
                case = case_lookup[case_id]
                lines.append("- %s — %s" % (case_id, case["title"]))
                lines.append("  Устройство: %s" % case["device"])
                lines.append("  Шаги: %s" % " → ".join(case["steps"]))
                lines.append("  Ожидание: %s" % case["expected"])
                lines.append("  Результат до исправления: %s" % case["actual"])
        if finding["check_names"]:
            lines.append("Автопроверки для повторения: %s" % ", ".join(finding["check_names"]))
        lines.append("")
    for title, execution in [
        ("Решения пользователя — не исполнять", "decision"),
        ("Инструменты аудита и правила — не изменять", "tooling"),
        ("Необязательные находки — не исполнять", "optional"),
    ]:
        findings = [
            finding for finding in data["findings"]
            if finding["status"] == "open" and finding["execution"] == execution
        ]
        if not findings:
            continue
        lines.extend(["## %s" % title, ""])
        for finding in findings:
            lines.append("- %s · %s · %s" % (
                finding["id"], finding["severity"], finding["title"]
            ))
            lines.append("  Почему важно: %s" % finding["impact"])
            lines.append("  Предлагаемое направление: %s" % finding["fix"])
            if finding["case_ids"]:
                lines.append("  Связанные сценарии: %s" % ", ".join(
                    "%s — %s" % (case_id, case_lookup[case_id]["title"])
                    for case_id in finding["case_ids"]
                ))
            if finding["check_names"]:
                lines.append("  Связанные проверки: %s" % ", ".join(finding["check_names"]))
        lines.append("")
    lines.extend([
        "## Завершение",
        "",
        "Перечитай полный diff и индекс. Вызови `lastarch-review` для финального self-check. В итоге перечисли новые сущности с числовой полезной нагрузкой и конкретными решениями, изменённые сущности, удаления/упрощения и результат Last Arch проверки.",
        "Сообщи, что исправлено, какие задачи отклонены и почему, какие тесты и сценарии прошли и что осталось непроверенным.",
        "После этого остановись. Старые артефакты не редактируй; повторный аудит релиза запускает пользователь вручную.",
        "",
    ])
    return "\n".join(lines)


def task_count_label(count):
    if count % 10 == 1 and count % 100 != 11:
        word = "задача"
    elif count % 10 in {2, 3, 4} and count % 100 not in {12, 13, 14}:
        word = "задачи"
    else:
        word = "задач"
    return "%d %s на исправление" % (count, word)


def slide_fix_plan(data):
    open_count = sum(
        finding["status"] == "open" and finding["execution"] == "fix"
        for finding in data["findings"]
    )
    if open_count:
        command = "Исполни план исправления из %s" % data["fix_plan_path"]
        open_label = task_count_label(open_count)
        action = (
            '<div class="store-card"><div class="store-head">'
            '<span class="store-lang">%s</span>'
            '<button type="button" class="copy-btn" data-copy="fix-plan-command">Скопировать команду</button>'
            '</div><pre class="store-note" id="fix-plan-command">%s</pre></div>'
            % (open_label, esc(command))
        )
    else:
        action = '<div class="empty-ok">Исполняемых исправлений нет. Решения, инструменты и необязательные находки не выполняются автоматически.</div>'
    return """
<section class="slide" data-title="План исправления">
  <div class="slide-inner">
    %s
    <p class="kicker">Отдельная сессия</p>
    <h2>План для исправления находок</h2>
    <p class="lead">Исправления запускаются только по явной команде в новой сессии. Решения, инструменты и необязательные находки не исполняются. После исправлений ты вручную запускаешь повторный аудит.</p>
    %s
  </div>
</section>""" % (top_line("План исправления"), action)


CSS = """
:root{--bg:#0c0a0d;--surface:#1b161c;--surface2:#241c24;--line:#3b3139;--line2:#5a4f57;--text:#f7f1f3;--muted:#bcadb4;--faint:#8f8189;--accent:#c05a5f;--accent-soft:#e2a9ac;--accent-deep:#3a2024;--blocker:#e48a8e;--critical:#e2a9ac;--major:#d6ac78;--minor:#9aafbd;--ok:#a8c3a5;--radius:18px;--sans:ui-sans-serif,-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,"Helvetica Neue",Arial,sans-serif;--mono:ui-monospace,SFMono-Regular,Menlo,Consolas,"Liberation Mono",monospace}
*{box-sizing:border-box}html,body{margin:0;padding:0;min-height:100%;background:var(--bg);color:var(--text);font-family:var(--sans);-webkit-font-smoothing:antialiased}html{scroll-behavior:smooth}body{overflow-x:hidden}
.deck{position:relative;min-height:100dvh;width:100%;overflow:visible;background:radial-gradient(900px 520px at 50% -10%,rgba(192,90,95,.18),transparent 65%),radial-gradient(600px 400px at 100% 110%,rgba(192,90,95,.08),transparent 70%),var(--bg)}
.deck:before{content:"";position:absolute;inset:0;pointer-events:none;background-image:linear-gradient(rgba(247,241,243,.025) 1px,transparent 1px),linear-gradient(90deg,rgba(247,241,243,.025) 1px,transparent 1px);background-size:56px 56px;mask-image:radial-gradient(ellipse at center,black 30%,transparent 85%)}
.slide{position:relative;display:flex;flex-direction:column;min-height:100dvh;padding:clamp(20px,3.2vw,42px) clamp(24px,5vw,72px) clamp(74px,8vh,96px);overflow:visible;border-bottom:1px solid rgba(247,241,243,.05);scroll-margin-top:0}.slide-inner{width:min(1180px,100%);margin:auto;flex:0 0 auto}.slide-inner.wide{width:min(1340px,100%)}
.topline{display:flex;align-items:center;justify-content:space-between;gap:16px;margin-bottom:clamp(12px,2vh,22px);user-select:none}
.brand{display:inline-flex;align-items:center;gap:10px;font-size:12px;letter-spacing:.12em;text-transform:uppercase;color:var(--muted);font-weight:600}
.brand-dot{width:8px;height:8px;border-radius:50%;background:var(--accent);box-shadow:0 0 0 4px rgba(192,90,95,.16)}
.phase-pill{display:inline-flex;align-items:center;padding:6px 12px;border-radius:999px;border:1px solid var(--line);background:rgba(27,22,28,.72);color:var(--muted);font-size:12px;font-weight:600;white-space:nowrap}
.kicker{margin:0 0 8px;color:var(--accent-soft);font-size:clamp(10.5px,1vw,12.5px);font-weight:700;letter-spacing:.14em;text-transform:uppercase}
h1,h2,h3,p{margin-top:0}h1{margin-bottom:16px;font-size:clamp(36px,5.2vw,68px);line-height:1.02;letter-spacing:-.035em;font-weight:700}h2{margin-bottom:clamp(12px,1.8vh,20px);font-size:clamp(24px,2.9vw,40px);line-height:1.08;letter-spacing:-.025em;font-weight:700}h3{margin-bottom:8px;font-size:clamp(14px,1.3vw,17px);line-height:1.25;font-weight:650}
.lead{max-width:900px;margin-bottom:16px;color:var(--muted);font-size:clamp(14px,1.3vw,18px);line-height:1.48}.cover .lead{max-width:780px;margin-bottom:22px}
.body-text{margin:0;color:var(--muted);font-size:clamp(12.5px,1.05vw,14.5px);line-height:1.5}.body-text+.body-text{margin-top:8px}.muted{color:var(--faint)}
.card{min-width:0;padding:clamp(12px,1.4vw,18px);border:1px solid var(--line);border-radius:var(--radius);background:linear-gradient(180deg,rgba(36,28,36,.9),rgba(27,22,28,.9))}.card.flat{background:rgba(27,22,28,.72)}.card h3{font-size:clamp(13px,1.15vw,15.5px)}
.tag{display:inline-flex;padding:4px 9px;border-radius:8px;border:1px solid var(--line);background:rgba(12,10,13,.45);color:var(--muted);font:600 11px/1.2 var(--mono)}.tag.accent{color:var(--accent-soft);border-color:rgba(226,169,172,.3);background:rgba(58,32,36,.5)}
.num{display:inline-flex;align-items:center;justify-content:center;width:28px;height:28px;border-radius:9px;background:var(--accent-deep);border:1px solid rgba(226,169,172,.24);color:var(--accent-soft);font:650 12px/1 var(--mono)}
.hero-badge{display:inline-flex;align-items:center;padding:7px 13px;margin-bottom:18px;border-radius:999px;border:1px solid rgba(226,169,172,.3);background:rgba(58,32,36,.45);color:var(--accent-soft);font:600 12px/1.2 var(--mono);letter-spacing:.04em;text-transform:uppercase}
.meta-row{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:22px}.meta-chip{display:inline-flex;padding:5px 10px;border-radius:9px;border:1px solid var(--line);background:rgba(12,10,13,.35);color:var(--muted);font:600 11.5px/1.2 var(--mono)}
.cover .slide-inner{margin:auto}.cover-bottom{display:flex;align-items:center;flex-wrap:wrap;gap:14px;margin-bottom:16px}.verdict-hero{display:flex;flex-direction:column;gap:4px;padding:12px 18px;border-radius:var(--radius);border:1px solid var(--line);background:rgba(27,22,28,.7)}.verdict-hero span{font-size:11px;text-transform:uppercase;letter-spacing:.08em;color:var(--faint);font-weight:650}.verdict-hero b{font:700 clamp(17px,1.7vw,24px)/1.15 var(--sans)}.verdict-hero.blocked b,.final-verdict.blocked b{color:var(--blocker)}.verdict-hero.risks b,.final-verdict.risks b{color:var(--major)}.verdict-hero.ready b,.final-verdict.ready b{color:var(--ok)}
.counts{display:flex;flex-wrap:wrap;gap:7px}.count-pill{display:inline-flex;align-items:baseline;gap:5px;padding:6px 10px;border-radius:9px;border:1px solid var(--line);background:rgba(12,10,13,.35);color:var(--muted);font:600 11.5px/1.2 var(--mono)}.count-pill b{font-size:14px;color:var(--text)}.count-pill.blocker b{color:var(--blocker)}.count-pill.critical b{color:var(--critical)}.count-pill.major b{color:var(--major)}.count-pill.minor b{color:var(--minor)}.count-pill.unverified b{color:var(--major)}
.cover-note{margin:0;color:var(--faint);font-size:12.5px;line-height:1.45}
.scope-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;margin-bottom:14px}.scope-card{padding:14px;border:1px solid var(--line);border-radius:var(--radius);background:linear-gradient(180deg,rgba(36,28,36,.9),rgba(27,22,28,.9))}.card-top{display:flex;align-items:center;justify-content:space-between;gap:10px;margin-bottom:10px}.scope-card h3{margin-bottom:7px}.scope-card p{margin:0 0 10px;color:var(--muted);font-size:12.5px;line-height:1.42;display:-webkit-box;-webkit-line-clamp:3;-webkit-box-orient:vertical;overflow:hidden}.scope-meta{display:flex;flex-wrap:wrap;gap:8px;color:var(--faint);font:600 10.5px/1.2 var(--mono)}.scope-meta .ok{color:var(--ok)}.scope-meta .bad{color:var(--blocker)}
.files-card{margin-top:4px}.file-list{display:flex;flex-wrap:wrap;gap:6px;max-height:150px;overflow:auto;margin-top:8px}.file-list.wide{max-height:460px;margin-top:0}.file-list code,.tech-list code{font:11px/1.4 var(--mono);padding:4px 7px;border-radius:6px;background:rgba(247,241,243,.06);color:#ecd9db;overflow-wrap:anywhere}.tech-list{display:flex;flex-wrap:wrap;gap:6px;margin-top:4px}
.ai-details{align-self:start;width:100%;border:1px solid var(--line);border-radius:10px;background:rgba(12,10,13,.28);color:var(--faint)}.ai-details summary{padding:8px 10px;cursor:pointer;font:600 11px/1.2 var(--sans);user-select:none}.ai-details[open] summary{color:var(--muted);border-bottom:1px solid var(--line)}.ai-details-body{padding:10px}.ai-details .finding-where{margin:0;padding:0 10px 10px}
.change-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14px;align-items:start}.change-col{display:grid;gap:10px}.bullets{margin:0;padding:0;list-style:none}.bullets li{position:relative;padding-left:15px;margin-bottom:7px;color:var(--muted);font-size:12.5px;line-height:1.42}.bullets li:last-child{margin-bottom:0}.bullets li:before{content:"";position:absolute;left:0;top:.55em;width:6px;height:6px;border-radius:2px;background:var(--accent);transform:rotate(45deg)}
.gallery-slide{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;margin-top:4px}.gallery-slide.dense{grid-template-columns:repeat(3,minmax(0,1fr))}.gallery-slide .shot img{height:185px}.gallery-slide.dense .shot img{height:135px}.gallery-slide .shot{min-height:120px}.empty-note{padding:14px;border:1px dashed var(--line);border-radius:12px;color:var(--faint);font-size:12.5px}
.shot{display:flex;flex-direction:column;gap:6px;padding:0;border:1px solid var(--line);border-radius:12px;background:#0b090c;overflow:hidden;cursor:zoom-in;text-align:left;color:var(--muted);font-family:var(--sans)}.shot:hover{border-color:var(--line2)}.shot img{display:block;width:100%;height:110px;object-fit:cover;background:#0b090c}.shot-cap{padding:6px 8px 7px;font-size:10.5px;line-height:1.3;color:var(--muted)}
.cases-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}.case-card{padding:14px;border:1px solid var(--line);border-radius:var(--radius);background:rgba(27,22,28,.74);min-width:0}.case-head{display:flex;align-items:flex-start;justify-content:space-between;gap:10px;margin-bottom:7px}.case-head h3{margin:3px 0 0;font-size:14px}.case-id{display:inline-block;font:650 10.5px/1.2 var(--mono);color:var(--accent-soft);margin-bottom:2px}.result{display:inline-flex;padding:4px 8px;border-radius:8px;font:700 10.5px/1.2 var(--mono);white-space:nowrap;flex:0 0 auto}.result.pass{color:var(--ok);background:rgba(168,195,165,.1);border:1px solid rgba(168,195,165,.28)}.result.fail{color:var(--blocker);background:rgba(228,138,142,.1);border:1px solid rgba(228,138,142,.3)}.result.unverified,.result.flaky{color:var(--major);background:rgba(214,172,120,.1);border:1px solid rgba(214,172,120,.3)}
.case-device{display:inline-block;margin-bottom:7px;color:var(--faint);font:10.5px/1.35 var(--mono)}.case-block{margin:0 0 7px}.block-label{display:block;margin-bottom:3px;color:var(--accent-soft);font:650 10px/1.2 var(--mono);text-transform:uppercase;letter-spacing:.06em}.steps{margin:0;padding-left:17px;color:var(--muted);font-size:12px;line-height:1.4}.steps li{margin-bottom:2px}.case-line{display:block;color:var(--muted);font-size:12px;line-height:1.42}.case-line b{color:var(--text)}.case-line.muted{color:var(--faint);font-size:11px;margin-top:2px}
.case-shots{display:grid;grid-template-columns:repeat(auto-fit,minmax(115px,1fr));gap:6px;margin-top:8px}.case-shots .shot img{height:72px}.case-shots .shot-cap{font-size:9.5px;padding:5px 6px 6px}
.findings-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}.finding-card{padding:14px;border:1px solid var(--line);border-left:3px solid var(--line2);border-radius:12px;background:rgba(27,22,28,.74)}.finding-card.sev-blocker{border-left-color:var(--blocker)}.finding-card.sev-critical{border-left-color:var(--critical)}.finding-card.sev-major{border-left-color:var(--major)}.finding-card.sev-minor{border-left-color:var(--minor)}.finding-card.sev-nit{border-left-color:var(--line2)}.finding-head{display:flex;align-items:center;flex-wrap:wrap;gap:7px;margin-bottom:7px}.severity{padding:3px 7px;border-radius:7px;background:rgba(12,10,13,.5);font:700 10.5px/1.2 var(--mono)}.severity.blocker{color:var(--blocker)}.severity.critical{color:var(--critical)}.severity.major{color:var(--major)}.severity.minor{color:var(--minor)}.severity.nit{color:var(--muted)}.finding-id{color:var(--faint);font:600 10.5px/1.2 var(--mono)}.finding-card h3{margin-bottom:5px;font-size:14px}.finding-where{margin:6px 0 0;color:var(--faint);font-size:11.5px;line-height:1.4}.finding-where code{font:10px/1.4 var(--mono);color:#ecd9db;overflow-wrap:anywhere}.finding-line{margin:0 0 5px;color:var(--muted);font-size:11.5px;line-height:1.4}.finding-line b{color:var(--text)}.finding-status{margin:6px 0 0;color:var(--faint);font:10.5px/1.2 var(--mono)}
.empty-ok{padding:18px;border:1px solid rgba(168,195,165,.28);border-radius:var(--radius);background:rgba(168,195,165,.07);color:var(--ok);font-size:16px;line-height:1.45}
.checks-top{display:flex;margin-bottom:12px}.table-wrap{border:1px solid var(--line);border-radius:var(--radius);background:rgba(27,22,28,.72);overflow:auto;max-height:430px}table{width:100%;border-collapse:collapse;font-size:12.5px}th,td{padding:9px 12px;text-align:left;vertical-align:top;border-bottom:1px solid var(--line)}th{color:var(--accent-soft);font-size:10.5px;letter-spacing:.05em;text-transform:uppercase;font-weight:650}td{color:var(--muted)}td strong{color:var(--text)}tr:last-child td{border-bottom:none}
.store-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}.store-card{padding:14px;border:1px solid var(--line);border-radius:var(--radius);background:rgba(27,22,28,.74);min-width:0}.store-head{display:flex;align-items:center;gap:9px;margin-bottom:9px}.store-lang{font:700 13px/1 var(--mono);color:var(--accent-soft)}.store-count{font:600 10.5px/1 var(--mono);color:var(--faint);margin-right:auto}.copy-btn{padding:5px 9px;border:1px solid var(--line2);border-radius:8px;background:rgba(12,10,13,.5);color:var(--muted);font:600 11px/1.2 var(--sans);cursor:pointer}.copy-btn:hover{color:var(--text);border-color:var(--accent-soft)}.store-note{margin:0;padding:12px;border:1px solid var(--line);border-radius:10px;background:#0b090c;color:var(--text);font:14px/1.5 var(--sans);white-space:pre-wrap;overflow-wrap:anywhere}
.check-list{display:grid;gap:8px;max-width:900px}.check-item{display:flex;align-items:flex-start;gap:10px;padding:11px 13px;border:1px solid var(--line);border-radius:12px;background:rgba(27,22,28,.72);color:var(--muted);font-size:13px;line-height:1.42}.box{flex:0 0 auto;width:14px;height:14px;margin-top:2px;border:1px solid var(--line2);border-radius:4px}
.final-verdict{display:flex;flex-direction:column;gap:5px;margin-bottom:16px;padding:16px 20px;border:1px solid var(--line);border-radius:var(--radius);background:rgba(27,22,28,.72);max-width:520px}.final-verdict span{font-size:11px;text-transform:uppercase;letter-spacing:.08em;color:var(--faint);font-weight:650}.final-verdict b{font:700 clamp(24px,3vw,38px)/1.08 var(--sans)}
.slide-footer{position:fixed;left:0;right:0;bottom:0;z-index:10;display:flex;align-items:center;justify-content:space-between;gap:16px;padding:10px clamp(24px,5vw,72px);background:linear-gradient(0deg,rgba(12,10,13,.96) 55%,rgba(12,10,13,0));color:var(--faint);font-size:11.5px;user-select:none}.progress-track{position:fixed;left:0;right:0;bottom:0;height:2px;background:rgba(247,241,243,.06);z-index:12}.progress-fill{height:100%;width:0;background:linear-gradient(90deg,var(--accent),var(--accent-soft));transition:width .18s ease}.nav-controls{display:inline-flex;align-items:center;gap:8px}.nav-btn{display:inline-flex;align-items:center;justify-content:center;width:32px;height:32px;border-radius:9px;border:1px solid var(--line);background:rgba(27,22,28,.8);color:var(--muted);font-size:15px;cursor:pointer}.nav-btn:hover{color:var(--text);border-color:var(--line2);background:var(--surface2)}.nav-btn:disabled{opacity:.35;cursor:default}.counter{min-width:62px;text-align:center;font-family:var(--mono);font-size:11.5px;color:var(--muted)}
.overview{position:fixed;inset:0;z-index:30;display:none;padding:clamp(24px,5vw,64px);background:rgba(8,7,9,.94);backdrop-filter:blur(10px);overflow-y:auto}.overview.open{display:block}.overview-head{display:flex;align-items:center;justify-content:space-between;margin-bottom:20px}.overview-head h2{margin:0;font-size:24px}.overview-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(230px,1fr));gap:10px;max-width:1200px}.overview-item{padding:12px 14px;border:1px solid var(--line);border-radius:12px;background:rgba(27,22,28,.7);color:var(--muted);text-align:left;cursor:pointer;font:13px/1.35 var(--sans)}.overview-item:hover,.overview-item.current{border-color:rgba(226,169,172,.45);background:rgba(58,32,36,.45);color:var(--text)}.overview-item b{display:block;margin-bottom:3px;color:var(--accent-soft);font:650 11px/1.2 var(--mono)}.overview-item span{display:block}
.lightbox{position:fixed;inset:0;z-index:40;display:none;align-items:center;justify-content:center;padding:32px;background:rgba(5,4,6,.92);cursor:zoom-out}.lightbox.open{display:flex}.lightbox figure{margin:0;max-width:92vw;max-height:92vh;display:flex;flex-direction:column;gap:10px;align-items:center}.lightbox img{max-width:92vw;max-height:80vh;object-fit:contain;border:1px solid var(--line2);border-radius:12px;image-rendering:auto}.lightbox figcaption{color:var(--muted);font-size:13px;text-align:center;max-width:800px}
@media(max-width:1050px){.change-grid{grid-template-columns:1fr}.cases-grid,.findings-grid,.store-grid{grid-template-columns:1fr}.scope-grid{grid-template-columns:1fr}}
@media(max-width:640px){.gallery-slide,.gallery-slide.dense{grid-template-columns:1fr}.topline{gap:8px}.phase-pill{display:none}.slide-footer{padding:8px 12px;justify-content:center}.slide-footer>div:first-child,.slide-footer>div:last-child{display:none}}
@media(prefers-reduced-motion:reduce){html{scroll-behavior:auto}.progress-fill{transition:none}}
@media print{html{scroll-behavior:auto}body{overflow:visible;background:#fff}.deck{min-height:0;overflow:visible;background:#fff}.deck:before,.slide-footer,.progress-track,.overview,.lightbox,.ai-details{display:none!important}.slide{position:static;display:flex!important;min-height:100vh;page-break-after:always;color:#111}}
"""

JS = """
(function(){
  const slides=Array.from(document.querySelectorAll('.slide'));
  const total=slides.length;
  const currentNum=document.getElementById('currentNum');
  const totalNum=document.getElementById('totalNum');
  const progressFill=document.getElementById('progressFill');
  const prevBtn=document.getElementById('prevBtn');
  const nextBtn=document.getElementById('nextBtn');
  const overview=document.getElementById('overview');
  const overviewGrid=document.getElementById('overviewGrid');
  const closeOverview=document.getElementById('closeOverview');
  const lightbox=document.getElementById('lightbox');
  const lightboxImg=document.getElementById('lightboxImg');
  const lightboxCap=document.getElementById('lightboxCaption');
  const IMAGES=window.__AUDIT_IMAGES||[];
  document.querySelectorAll('img[data-img]').forEach(img=>{const i=Number(img.dataset.img);if(IMAGES[i])img.src=IMAGES[i];});
  let index=0;
  let ticking=false;
  totalNum.textContent=String(total);
  slides.forEach((slide,i)=>{slide.id='slide-'+(i+1);});
  function clamp(v){return Math.max(0,Math.min(total-1,v));}
  function setCurrent(next){
    index=clamp(next);
    currentNum.textContent=String(index+1);
    progressFill.style.width=String(((index+1)/total)*100)+'%';
    prevBtn.disabled=index===0;nextBtn.disabled=index===total-1;
    Array.from(overviewGrid.children).forEach((item,i)=>item.classList.toggle('current',i===index));
  }
  function goTo(next,updateHash,smooth){
    const target=clamp(next);
    setCurrent(target);
    if(updateHash!==false){history.replaceState(null,'','#slide-'+(target+1));}
    slides[target].scrollIntoView({behavior:smooth===false?'auto':'smooth',block:'start'});
  }
  function toggleOverview(open){const isOpen=typeof open==='boolean'?open:!overview.classList.contains('open');overview.classList.toggle('open',isOpen);overview.setAttribute('aria-hidden',isOpen?'false':'true');}
  slides.forEach((slide,i)=>{
    const button=document.createElement('button');
    button.className='overview-item';button.type='button';
    button.innerHTML='<b>'+String(i+1).padStart(2,'0')+'</b><span>'+((slide.dataset.title||'Раздел'))+'</span>';
    button.addEventListener('click',()=>{goTo(i,true,true);toggleOverview(false);});
    overviewGrid.appendChild(button);
  });
  prevBtn.addEventListener('click',()=>goTo(index-1,true,true));
  nextBtn.addEventListener('click',()=>goTo(index+1,true,true));
  closeOverview.addEventListener('click',()=>toggleOverview(false));
  overview.addEventListener('click',e=>{if(e.target===overview)toggleOverview(false);});
  document.addEventListener('click',e=>{
    const shot=e.target.closest('.shot');
    if(shot){
      const img=shot.querySelector('img');
      if(img){lightboxImg.src=img.src;lightboxCap.textContent=shot.dataset.caption||'';lightbox.classList.add('open');}
      return;
    }
    const copy=e.target.closest('.copy-btn');
    if(copy){
      const target=document.getElementById(copy.dataset.copy);
      if(!target)return;
      const text=target.textContent;
      const done=()=>{const prev=copy.textContent;copy.textContent='Скопировано';setTimeout(()=>{copy.textContent=prev;},1200);};
      const fallback=()=>{const ta=document.createElement('textarea');ta.value=text;ta.style.position='fixed';ta.style.opacity='0';document.body.appendChild(ta);ta.select();try{document.execCommand('copy');done();}catch(_e){}ta.remove();};
      if(navigator.clipboard&&window.isSecureContext){navigator.clipboard.writeText(text).then(done).catch(fallback);}else{fallback();}
    }
  });
  lightbox.addEventListener('click',()=>lightbox.classList.remove('open'));
  document.addEventListener('keydown',e=>{
    if(e.key==='Escape'){
      if(lightbox.classList.contains('open')){lightbox.classList.remove('open');return;}
      toggleOverview();return;
    }
    if(overview.classList.contains('open'))return;
    if(e.key==='o'||e.key==='O'){e.preventDefault();toggleOverview(true);}
  });
  function syncCurrent(){
    const marker=window.innerHeight*.35;
    let current=0;
    slides.forEach((slide,i)=>{if(slide.getBoundingClientRect().top<=marker)current=i;});
    setCurrent(current);ticking=false;
  }
  window.addEventListener('scroll',()=>{if(!ticking){ticking=true;requestAnimationFrame(syncCurrent);}},{passive:true});
  window.addEventListener('resize',syncCurrent);
  function readHash(){const m=/^#slide-(\\d+)$/.exec(location.hash);if(m)goTo(Number(m[1])-1,false,false);else syncCurrent();}
  window.addEventListener('hashchange',readHash);
  setCurrent(0);readHash();
})();
"""


def build_html(data, images):
    slides = [slide_cover(data)]
    slides.extend(slides_findings(data))
    unverified = slide_unverified(data)
    if unverified:
        slides.append(unverified)
    slides.append(slide_fix_plan(data))
    slides.extend(slides_scope(data))
    for change in data["changes"]:
        slides.append(slide_change_overview(data, change))
        slides.extend(slides_change_gallery(data, change))
        slides.extend(slides_cases(data, change))
    slides.append(slide_checks(data))
    slides.extend(slides_store_notes(data))
    slides.append(slide_final(data))
    slides_html = "\n".join(slides)
    images_json = json.dumps(images.uris, ensure_ascii=False).replace("</", "<\\/")
    title = "Проверка перед релизом · %s · изменения перед релизом" % data["app"]
    return (
        "<!DOCTYPE html>\n<html lang=\"ru\">\n<head>\n<meta charset=\"utf-8\">"
        "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
        "<title>%s</title>\n<style>%s</style>\n</head>\n<body>\n"
        "<main class=\"deck\" id=\"deck\">\n%s\n</main>\n"
        "<footer class=\"slide-footer\">"
        "<div>Проверка перед релизом · %s</div>"
        "<div class=\"nav-controls\">"
        "<button class=\"nav-btn\" id=\"prevBtn\" aria-label=\"Предыдущий раздел\">↑</button>"
        "<span class=\"counter\"><span id=\"currentNum\">1</span> / <span id=\"totalNum\">1</span></span>"
        "<button class=\"nav-btn\" id=\"nextBtn\" aria-label=\"Следующий раздел\">↓</button></div>"
        "<div>Обычная прокрутка · Esc — содержание · клик по скрину — увеличить</div></footer>"
        "<div class=\"progress-track\"><div class=\"progress-fill\" id=\"progressFill\"></div></div>"
        "<div class=\"overview\" id=\"overview\" aria-hidden=\"true\">"
        "<div class=\"overview-head\"><h2>Содержание</h2>"
        "<button class=\"nav-btn\" id=\"closeOverview\" aria-label=\"Закрыть\">×</button></div>"
        "<div class=\"overview-grid\" id=\"overviewGrid\"></div></div>"
        "<div class=\"lightbox\" id=\"lightbox\"><figure>"
        "<img id=\"lightboxImg\" alt=\"Увеличенный скриншот\">"
        "<figcaption id=\"lightboxCaption\"></figcaption></figure></div>"
        "<script>window.__AUDIT_IMAGES=%s;</script>"
        "<script>%s</script>\n</body>\n</html>\n"
        % (esc(title), CSS, slides_html, esc(data["app"]), images_json, JS)
    )


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("data")
    parser.add_argument("--screens-dir", required=True)
    parser.add_argument("--evidence", required=True)
    parser.add_argument("--out", required=True)
    args = parser.parse_args()
    if not os.path.isfile(args.data):
        die("data file not found: %s" % args.data)
    if not os.path.isfile(args.evidence):
        die("evidence file not found: %s" % args.evidence)
    if not os.path.isdir(args.screens_dir):
        die("screens dir not found: %s" % args.screens_dir)
    try:
        with open(args.data, "r", encoding="utf-8") as handle:
            raw = json.load(handle)
        with open(args.evidence, "r", encoding="utf-8") as handle:
            evidence = json.load(handle)
    except json.JSONDecodeError as error:
        die("invalid JSON: %s" % error)
    images = ImageStore(os.path.abspath(args.screens_dir))
    audit_out = os.path.dirname(os.path.abspath(args.data))
    data = validate_and_prepare(raw, images, evidence, audit_out)
    html_text = build_html(data, images)
    fix_plan_text = build_fix_plan(data)
    out_dir = os.path.dirname(os.path.abspath(args.out))
    os.makedirs(out_dir, exist_ok=True)
    with open(args.out, "w", encoding="utf-8") as handle:
        handle.write(html_text)
    fix_plan_file = os.path.join(audit_out, "fix-plan.md")
    with open(fix_plan_file, "w", encoding="utf-8") as handle:
        handle.write(fix_plan_text)
    slides_count = html_text.count('<section class="slide')
    print("presentation: %s" % os.path.abspath(args.out))
    print("fix plan: %s" % os.path.abspath(fix_plan_file))
    print("sections: %d, changes: %d, cases: %d, screenshots embedded: %d, size: %.2f MB" % (
        slides_count, len(data["changes"]), data["total_cases"],
        len(images.cache), os.path.getsize(args.out) / (1024 * 1024),
    ))


if __name__ == "__main__":
    sys.exit(main())
