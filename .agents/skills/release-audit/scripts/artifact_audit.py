#!/usr/bin/env python3
"""Deterministic audit of a built APK for release readiness.

Usage:
    artifact_audit.py <path/to/app.apk> [--mode auto|debug|release]

Uses Android SDK tools (aapt2 + apkanalyzer). Prints metadata, manifest flags,
permissions, exported components, mapping/native symbol presence and warnings.
"""
import argparse
import glob
import hashlib
import os
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

ANDROID_NS = "{http://schemas.android.com/apk/res/android}"
EXPECTED_APP_EXPORTED = {
    "epicarchitect.breakbadhabits.MainActivity",
    "epicarchitect.breakbadhabits.widget.HabitsAppWidgetConfigActivity",
    "epicarchitect.breakbadhabits.widget.HabitsAppWidgetProvider",
}


def parse_args():
    parser = argparse.ArgumentParser()
    parser.add_argument("apk")
    parser.add_argument("--mode", choices=["auto", "debug", "release"], default="auto")
    return parser.parse_args()


def sdk_root():
    candidates = [
        os.environ.get("ANDROID_HOME"),
        os.environ.get("ANDROID_SDK_ROOT"),
        os.path.expanduser("~/Library/Android/sdk"),
        os.path.expanduser("~/Android/Sdk"),
    ]
    for candidate in candidates:
        if candidate and os.path.isdir(candidate):
            return candidate
    return None


def version_key(path):
    numbers = re.findall(r"\d+", os.path.basename(os.path.dirname(path)))
    return [int(n) for n in numbers] or [0]


def find_aapt2(sdk):
    override = os.environ.get("AAPT2")
    if override and os.path.isfile(override):
        return override
    if not sdk:
        return None
    candidates = glob.glob(os.path.join(sdk, "build-tools", "*", "aapt2"))
    candidates = [p for p in candidates if os.path.isfile(p)]
    if not candidates:
        return None
    return sorted(candidates, key=version_key)[-1]


def find_apkanalyzer(sdk):
    override = os.environ.get("APKANALYZER")
    if override and os.path.isfile(override):
        return override
    if not sdk:
        return None
    candidates = [
        os.path.join(sdk, "cmdline-tools", "latest", "bin", "apkanalyzer"),
        *glob.glob(os.path.join(sdk, "cmdline-tools", "*", "bin", "apkanalyzer")),
    ]
    for candidate in candidates:
        if os.path.isfile(candidate):
            return candidate
    return None


def run_tool(cmd):
    result = subprocess.run(cmd, capture_output=True, text=True)
    if result.returncode != 0:
        sys.stderr.write("ERROR: %s\n%s\n" % (" ".join(cmd), result.stderr.strip()))
        return None
    return result.stdout


def android_attr(element, name):
    return element.attrib.get(ANDROID_NS + name)


def sha256_of(path):
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def parse_badging(text):
    data = {}

    def grab(pattern, default=""):
        match = re.search(pattern, text, multi_line)
        return match.group(1) if match else default

    multi_line = re.MULTILINE
    data["package"] = grab(r"^package: name='([^']*)'")
    data["version_code"] = grab(r"^package: .*?versionCode='([^']*)'")
    data["version_name"] = grab(r"^package: .*?versionName='([^']*)'")
    data["min_sdk"] = grab(r"^minSdkVersion:'([^']*)'")
    data["target_sdk"] = grab(r"^targetSdkVersion:'([^']*)'")
    data["label"] = grab(r"^application-label:'([^']*)'")
    data["native_code"] = grab(r"^native-code: (.*)$")
    return data


def parse_manifest(xml_text):
    root = ET.fromstring(xml_text)
    uses_sdk = root.find("uses-sdk")
    application = root.find("application")
    permissions = []
    for element in root.findall("uses-permission") + root.findall("uses-permission-sdk-23"):
        name = android_attr(element, "name")
        if name:
            permissions.append(name)
    components = []
    if application is not None:
        for tag in ("activity", "activity-alias", "service", "receiver", "provider"):
            for element in application.findall(tag):
                name = android_attr(element, "name") or ""
                if name.startswith("."):
                    name = (root.attrib.get("package") or "") + name
                actions = []
                for intent_filter in element.findall("intent-filter"):
                    for action in intent_filter.findall("action"):
                        action_name = android_attr(action, "name")
                        if action_name:
                            actions.append(action_name)
                components.append({
                    "tag": tag,
                    "name": name,
                    "exported": android_attr(element, "exported"),
                    "permission": android_attr(element, "permission"),
                    "authorities": android_attr(element, "authorities"),
                    "actions": actions,
                    "has_filter": bool(actions),
                })
    return root, uses_sdk, application, permissions, components


def derive_mapping_paths(apk):
    normalized = os.path.abspath(apk)
    match = re.search(r"/apk/([^/]+)/([^/]+)/[^/]+\.apk$", normalized)
    if not match:
        return None, None
    flavor, build_type = match.group(1), match.group(2)
    outputs_root = normalized.split("/apk/")[0]
    title = build_type[:1].upper() + build_type[1:]
    mapping = os.path.join(outputs_root, "mapping", flavor + title, "mapping.txt")
    symbols = os.path.join(
        outputs_root, "native-debug-symbols", flavor + title, "native-debug-symbols.zip"
    )
    return mapping, symbols


def main():
    args = parse_args()
    apk = os.path.abspath(args.apk)
    if not os.path.isfile(apk):
        sys.stderr.write("ERROR: APK not found: %s\n" % apk)
        return 2
    if apk.lower().endswith(".aab"):
        sys.stderr.write(
            "ERROR: this script audits APKs. For AAB use bundletool "
            "(`bundletool dump manifest --bundle <app.aab>`) or install "
            "the universal APK from bundletool on the emulator.\n"
        )
        return 2

    sdk = sdk_root()
    aapt2 = find_aapt2(sdk)
    apkanalyzer = find_apkanalyzer(sdk)
    if not aapt2:
        sys.stderr.write("ERROR: aapt2 not found (set ANDROID_HOME or AAPT2)\n")
        return 2
    if not apkanalyzer:
        sys.stderr.write("ERROR: apkanalyzer not found (set ANDROID_HOME or APKANALYZER)\n")
        return 2

    badging_text = run_tool([aapt2, "dump", "badging", apk])
    manifest_text = run_tool([apkanalyzer, "manifest", "print", apk])
    if badging_text is None or manifest_text is None:
        return 2

    badging = parse_badging(badging_text)
    root, uses_sdk, application, permissions, components = parse_manifest(manifest_text)
    manifest_package = root.attrib.get("package") or badging["package"]
    version_code = root.attrib.get(ANDROID_NS + "versionCode") or badging["version_code"]
    version_name = root.attrib.get(ANDROID_NS + "versionName") or badging["version_name"]
    min_sdk = android_attr(uses_sdk, "minSdkVersion") if uses_sdk is not None else badging["min_sdk"]
    target_sdk = (
        android_attr(uses_sdk, "targetSdkVersion") if uses_sdk is not None else badging["target_sdk"]
    )
    app_class = (android_attr(application, "name") if application is not None else "") or ""
    app_namespace = app_class.rsplit(".", 1)[0] if "." in app_class else manifest_package

    if args.mode == "auto":
        lower = apk.lower()
        mode = "release" if ("-release" in lower or "/release/" in lower) else (
            "debug" if ("-debug" in lower or "/debug/" in lower) else "unknown"
        )
    else:
        mode = args.mode

    debuggable = android_attr(application, "debuggable") if application is not None else None
    allow_backup = android_attr(application, "allowBackup") if application is not None else None
    full_backup = (
        android_attr(application, "fullBackupContent") if application is not None else None
    )
    data_rules = (
        android_attr(application, "dataExtractionRules") if application is not None else None
    )
    cleartext = (
        android_attr(application, "usesCleartextTraffic") if application is not None else None
    )
    network_config = (
        android_attr(application, "networkSecurityConfig") if application is not None else None
    )
    locale_config = android_attr(application, "localeConfig") if application is not None else None
    back_callback = (
        android_attr(application, "enableOnBackInvokedCallback")
        if application is not None else None
    )

    findings = []
    infos = []

    def is_app_component(name):
        return name == app_namespace or name.startswith(app_namespace + ".")

    exported = [component for component in components if component["exported"] == "true"]
    app_exported = sorted(c["name"] for c in exported if is_app_component(c["name"]))
    sdk_exported = sorted(c["name"] for c in exported if not is_app_component(c["name"]))

    if mode == "release" and (debuggable or "false").lower() == "true":
        findings.append("CRITICAL: release APK is debuggable=true")
    if (allow_backup or "").lower() != "false":
        findings.append("WARN: android:allowBackup is not false (got %r)" % allow_backup)
    if (cleartext or "").lower() == "true":
        findings.append("WARN: android:usesCleartextTraffic=true")
    if network_config:
        infos.append("custom networkSecurityConfig present: %s" % network_config)
    if debuggable is None:
        infos.append("android:debuggable not set (default false)")
    if data_rules is None and (allow_backup or "").lower() != "false":
        findings.append("WARN: no dataExtractionRules while backup is not disabled")
    for component in components:
        if component["exported"] is None and component["has_filter"]:
            findings.append(
                "WARN: %s %s has intent-filter but no android:exported"
                % (component["tag"], component["name"])
            )
    unexpected_app_exported = sorted(set(app_exported) - EXPECTED_APP_EXPORTED)
    for name in unexpected_app_exported:
        findings.append("WARN: unexpected exported app component: %s" % name)
    missing_expected_exported = sorted(EXPECTED_APP_EXPORTED - set(app_exported))
    for name in missing_expected_exported:
        infos.append("expected exported app component not found: %s" % name)
    for component in components:
        if component["name"] in sdk_exported and not component["permission"]:
            infos.append(
                "SDK exported component without permission: %s %s%s"
                % (
                    component["tag"],
                    component["name"],
                    (" authorities=" + component["authorities"]) if component["authorities"] else "",
                )
            )

    mapping, symbols = derive_mapping_paths(apk)
    mapping_exists = bool(mapping and os.path.isfile(mapping))
    symbols_exists = bool(symbols and os.path.isfile(symbols))
    if mode == "release" and not mapping_exists:
        findings.append("WARN: mapping.txt not found next to release outputs (%s)" % mapping)

    size_bytes = os.path.getsize(apk)
    print("Artifact: %s" % apk)
    print("Mode: %s" % mode)
    print("Size: %.2f MB (%d bytes)" % (size_bytes / (1024 * 1024), size_bytes))
    print("SHA-256: %s" % sha256_of(apk))
    print("Package: %s" % manifest_package)
    print("Version: versionCode=%s versionName=%s" % (version_code, version_name))
    print("SDK: min=%s target=%s" % (min_sdk, target_sdk))
    print("Label: %s" % badging["label"])
    print("Native code: %s" % (badging["native_code"] or "(none)"))
    print("")
    print("Manifest flags:")
    print("  debuggable=%s" % debuggable)
    print("  allowBackup=%s" % allow_backup)
    print("  fullBackupContent=%s" % full_backup)
    print("  dataExtractionRules=%s" % data_rules)
    print("  localeConfig=%s" % locale_config)
    print("  usesCleartextTraffic=%s" % cleartext)
    print("  networkSecurityConfig=%s" % network_config)
    print("  enableOnBackInvokedCallback=%s" % back_callback)
    print("")
    print("Permissions (%d):" % len(permissions))
    for permission in sorted(permissions):
        print("  %s" % permission)
    print("")
    print("Exported components (%d):" % len(exported))
    for component in sorted(exported, key=lambda c: (c["tag"], c["name"])):
        owner = "APP" if is_app_component(component["name"]) else "SDK"
        details = []
        if component["permission"]:
            details.append("permission=%s" % component["permission"])
        if component["authorities"]:
            details.append("authorities=%s" % component["authorities"])
        if component["actions"]:
            details.append("actions=%s" % ",".join(sorted(component["actions"])))
        print(
            "  [%s] %s %s%s"
            % (owner, component["tag"], component["name"], (" " + " ".join(details)) if details else "")
        )
    print("")
    print("Checks:")
    if mode == "release" and (debuggable or "false").lower() != "true":
        print("  [OK] release build is not debuggable")
    if (allow_backup or "").lower() == "false":
        print("  [OK] allowBackup=false")
    if app_exported:
        print("  [OK] app-owned exported components match expected set" if not unexpected_app_exported
              else "  [REVIEW] app-owned exported components differ from expected set")
    for info in infos:
        print("  [INFO] %s" % info)
    for finding in findings:
        print("  [%s]" % finding)
    print("")
    print("Release helper artifacts:")
    print("  mapping: %s%s" % (mapping or "(n/a)", " (exists)" if mapping_exists else " (missing)"))
    print("  native symbols: %s%s" % (
        symbols or "(n/a)", " (exists)" if symbols_exists else " (missing)"))
    print("")
    warnings = sum(1 for f in findings if f.startswith("WARN") or f.startswith("CRITICAL"))
    print("WARNINGS: %d" % warnings)
    return 0


if __name__ == "__main__":
    sys.exit(main())
