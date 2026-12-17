#!/usr/bin/env python3
"""Validate RU/EN store release notes ("What's new") for Google Play + RuStore.

Usage:
    store_notes_check.py --ru store-notes/ru.txt --en store-notes/en.txt [--max-chars 500] [--json]

Rules:
- Same RU/EN pair is used for both Google Play and RuStore (single text, no store names).
- <= max-chars Unicode characters per language (including spaces/newlines); Google Play
  limit is 500, RuStore accepts more, so 500 fits both.
- Plain text only: no HTML, Markdown syntax/links, no URLs.
- No internal dev terms (Detekt, R8, Compose, versionCode, etc.).
- RU and EN must have the same number of non-empty lines and bullet lines.
"""
import argparse
import json
import os
import re
import sys

URL_RE = re.compile(r"https?://|www\.", re.IGNORECASE)
HTML_RE = re.compile(r"<[^>]+>")
MARKDOWN_RE = re.compile(r"\*\*|__|^\s*#{1,6}\s|^\s*[-*]\s|\[[^\]]*\]\([^)]*\)")
STORE_RE = re.compile(r"google\s*play|rustore|app\s*store|гугл\s*плей|рустор", re.IGNORECASE)
DEV_TERMS_RE = re.compile(
    r"\b(?:detekt|r8|proguard|kotlin|compose|apk|aab|activity|receiver|dao|room|"
    r"versioncode|versionname|androidmanifest|refactor\w*|runcatching|exception)\b|"
    r"рефактор\w*|юнит-тест\w*|активити|манифест",
    re.IGNORECASE,
)


def die(message):
    sys.stderr.write("ERROR: %s\n" % message)
    sys.exit(2)


def normalize(text):
    return text.replace("\r\n", "\n").replace("\r", "\n").strip()


def read_text(path, label):
    if not os.path.isfile(path):
        die("%s file not found: %s" % (label, path))
    try:
        with open(path, "r", encoding="utf-8") as handle:
            return normalize(handle.read())
    except UnicodeDecodeError as error:
        die("%s is not valid UTF-8: %s" % (label, error))


def bullets_of(lines):
    return [line for line in lines if line.lstrip().startswith("•")]


def validate(text, label, max_chars, errors, warnings):
    chars = len(text)
    if not text:
        errors.append("%s: text is empty" % label)
    if chars > max_chars:
        errors.append("%s: %d chars exceeds limit %d by %d" % (
            label, chars, max_chars, chars - max_chars))
    elif chars > int(max_chars * 0.95):
        warnings.append("%s: %d/%d chars (near limit)" % (label, chars, max_chars))
    if HTML_RE.search(text):
        errors.append("%s: HTML tags are not allowed" % label)
    if MARKDOWN_RE.search(text):
        errors.append("%s: Markdown syntax is not allowed (use plain text or '• ' bullets)" % label)
    if URL_RE.search(text):
        errors.append("%s: URLs/links are not allowed in store release notes" % label)
    store_match = STORE_RE.search(text)
    if store_match:
        errors.append(
            "%s: mentions a store name %r; the same text is used for Google Play and RuStore"
            % (label, store_match.group(0))
        )
    dev_match = DEV_TERMS_RE.search(text)
    if dev_match:
        errors.append(
            "%s: internal/dev term %r is not user-facing; describe user-visible changes only"
            % (label, dev_match.group(0))
        )
    lines = [line.strip() for line in text.splitlines() if line.strip()]
    if not lines:
        errors.append("%s: no non-empty lines" % label)
    return chars, lines


def validate_pair(ru_text, en_text, max_chars):
    ru_text = normalize(ru_text)
    en_text = normalize(en_text)
    errors = []
    warnings = []
    ru_chars, ru_lines = validate(ru_text, "RU", max_chars, errors, warnings)
    en_chars, en_lines = validate(en_text, "EN", max_chars, errors, warnings)

    ru_bullets = bullets_of(ru_lines)
    en_bullets = bullets_of(en_lines)
    if len(ru_lines) != len(en_lines):
        errors.append(
            "structure: RU has %d non-empty lines, EN has %d (must match)"
            % (len(ru_lines), len(en_lines))
        )
    if len(ru_bullets) != len(en_bullets):
        errors.append(
            "structure: RU has %d bullet lines, EN has %d (must match)"
            % (len(ru_bullets), len(en_bullets))
        )
    if not ru_bullets and len(ru_lines) > 1 and len(en_lines) > 1:
        if len(ru_lines) != len(en_lines):
            errors.append("structure: line counts differ and no bullet markers found")

    return {
        "ok": not errors,
        "max_chars": max_chars,
        "ru": {"chars": ru_chars, "lines": len(ru_lines), "bullets": len(ru_bullets)},
        "en": {"chars": en_chars, "lines": len(en_lines), "bullets": len(en_bullets)},
        "errors": errors,
        "warnings": warnings,
        "stores": ["Google Play", "RuStore"],
        "note": "single RU/EN pair for both stores; 500-char cap fits Google Play and RuStore",
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--ru", required=True)
    parser.add_argument("--en", required=True)
    parser.add_argument("--max-chars", type=int, default=500)
    parser.add_argument("--json", action="store_true")
    args = parser.parse_args()

    if args.max_chars <= 0:
        die("--max-chars must be positive")

    ru_text = read_text(args.ru, "RU")
    en_text = read_text(args.en, "EN")
    result = validate_pair(ru_text, en_text, args.max_chars)
    errors = result["errors"]
    warnings = result["warnings"]
    ru_chars = result["ru"]["chars"]
    en_chars = result["en"]["chars"]
    ru_lines = result["ru"]["lines"]
    en_lines = result["en"]["lines"]
    ru_bullets = result["ru"]["bullets"]
    en_bullets = result["en"]["bullets"]


    if args.json:
        print(json.dumps(result, ensure_ascii=False, indent=2))
        return 0 if not errors else 1

    print("Store notes check: %s" % ("OK" if not errors else "FAILED"))
    print("RU: %d/%d chars, %d line(s), %d bullet(s)" % (
        ru_chars, args.max_chars, ru_lines, ru_bullets))
    print("EN: %d/%d chars, %d line(s), %d bullet(s)" % (
        en_chars, args.max_chars, en_lines, en_bullets))
    print("Usage: one shared RU/EN pair for both Google Play and RuStore (Play 500-char limit).")
    for warning in warnings:
        print("[WARN] %s" % warning)
    for error in errors:
        print("[ERROR] %s" % error)
    if errors:
        print("Fix the errors and run again.")
    return 0 if not errors else 1


if __name__ == "__main__":
    sys.exit(main())
