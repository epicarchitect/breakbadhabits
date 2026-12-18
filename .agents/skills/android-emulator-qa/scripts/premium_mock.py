#!/usr/bin/env python3
"""Build and control an external debug-only PremiumStore test double."""

import argparse
import json
import os
import shlex
import shutil
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
ASSET = Path(__file__).resolve().parent.parent / "assets" / "premium" / "QaPremiumInstrumentation.kt"
PKG = "kolmachikhin.alexander.breakbadhabits"
RUNNER = "epicarchitect.breakbadhabits.qa.QaPremiumInstrumentation"
STATES = ("active", "free", "preserve")
OUTCOMES = ("success", "cancelled", "pending", "failed")


def fail(message):
    raise SystemExit("premium_mock.py: " + message)


def adb_path():
    configured = os.environ.get("ADB")
    if configured:
        return configured
    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    sdk_path = Path(sdk) if sdk else Path.home() / "Library" / "Android" / "sdk"
    return str(sdk_path / "platform-tools" / "adb")


def run(command, **kwargs):
    printable = shlex.join(str(item) for item in command)
    print("+ " + printable)
    subprocess.run(
        [str(item) for item in command],
        cwd=ROOT,
        check=True,
        **kwargs,
    )


def output(command):
    return subprocess.check_output(
        [str(item) for item in command],
        cwd=ROOT,
        text=True,
        stderr=subprocess.DEVNULL,
    )


def resolve_serial(configured):
    if configured:
        return configured
    devices = output([adb_path(), "devices"])
    serials = [
        line.split()[0]
        for line in devices.splitlines()[1:]
        if line.strip() and line.split()[1] == "device"
    ]
    serial = next((item for item in serials if item.startswith("emulator-")), None)
    serial = serial or (serials[0] if serials else None)
    if not serial:
        fail("no connected device; boot an emulator first")
    return serial


def adb(serial, *args):
    return [adb_path(), "-s", serial, *args]


def stop_packages(serial):
    run(adb(serial, "shell", "am", "force-stop", PKG))
    run(adb(serial, "shell", "am", "force-stop", PKG + ".test"))


def generate(destination):
    destination = destination.resolve()
    source_dir = destination / "src"
    package_dir = source_dir / "epicarchitect" / "breakbadhabits" / "qa"
    package_dir.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(ASSET, package_dir / ASSET.name)
    init_script = destination / "premium-mock.init.gradle"
    init_script.write_text(
        "allprojects {\n"
        "    afterEvaluate { project ->\n"
        "        if (project.path == ':android-app') {\n"
        "            def android = project.extensions.getByName('android')\n"
        "            android.defaultConfig.testInstrumentationRunner = " + json.dumps(RUNNER) + "\n"
        "            android.sourceSets.getByName('androidTest').kotlin.srcDir("
        + json.dumps(str(source_dir)) + ")\n"
        "        }\n"
        "    }\n"
        "}\n",
        encoding="utf-8",
    )
    print("Premium mock sources: " + str(package_dir / ASSET.name))
    print("Gradle init script: " + str(init_script))
    return init_script


def newest_apk(directory):
    apks = list(directory.glob("*.apk"))
    if not apks:
        fail("APK not found in " + str(directory))
    return max(apks, key=lambda path: path.stat().st_mtime)


def install(args):
    serial = resolve_serial(args.serial)
    init_script = generate(args.out)
    run([
        ROOT / "gradlew",
        "-I",
        init_script,
        ":android-app:assembleRustoreDebugAndroidTest",
    ])
    app_apk = newest_apk(ROOT / "android-app" / "build" / "outputs" / "apk" / "rustore" / "debug")
    test_apk = newest_apk(
        ROOT / "android-app" / "build" / "outputs" / "apk" / "androidTest" / "rustore" / "debug"
    )
    stop_packages(serial)
    run(adb(serial, "install", "-r", "-g", app_apk))
    run(adb(serial, "install", "-r", "-g", test_apk))
    print("Installed the unchanged debug app and its external Premium mock.")


def wait_for_app(serial):
    deadline = time.monotonic() + 45
    last_state = ""
    while time.monotonic() < deadline:
        last_state = output(adb(serial, "shell", "dumpsys", "activity", "activities"))
        top_lines = [
            line.strip()
            for line in last_state.splitlines()
            if "topResumedActivity=" in line
        ]
        if any(PKG in line for line in top_lines):
            print("Premium mock is ready; MainActivity is visible.")
            return
        time.sleep(0.5)
    fail(
        "MainActivity did not become visible within 45 seconds; "
        "inspect the foreground activity and logcat. Last state:\n" + last_state[-4000:]
    )


def start(args):
    serial = resolve_serial(args.serial)
    stop_packages(serial)
    run(adb(
        serial,
        "shell",
        "am",
        "instrument",
        "-r",
        "-e",
        "premiumState",
        args.state,
        "-e",
        "purchaseOutcome",
        args.outcome,
        PKG + ".test/" + RUNNER,
    ))
    wait_for_app(serial)


def set_outcome(args):
    serial = resolve_serial(args.serial)
    remote = (
        "run-as " + PKG + " sh -c \"printf '%s' '" + args.outcome
        + "' > files/qa-premium-purchase\""
    )
    run(adb(serial, "shell", remote))
    print("Next purchase outcome: " + args.outcome)


def stop(args):
    serial = resolve_serial(args.serial)
    stop_packages(serial)
    print("Premium mock stopped. Clear app data before ordinary runtime scenarios.")


def default_out():
    audit_out = Path(os.environ.get("AUDIT_OUT", str(ROOT / "build" / "android-emulator-qa" / "current")))
    return audit_out / "premium-mock"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", default=os.environ.get("ANDROID_SERIAL"))
    parser.add_argument("--out", type=Path, default=default_out())
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("generate", help="write external androidTest sources and Gradle init script")
    commands.add_parser("install", help="build and install the RuStore debug app and Premium mock")
    start_parser = commands.add_parser("start", help="start the app with a mocked PremiumStore")
    start_parser.add_argument("--state", choices=STATES, default="preserve")
    start_parser.add_argument("--outcome", choices=OUTCOMES, default="success")
    outcome_parser = commands.add_parser("outcome", help="set the next purchase result")
    outcome_parser.add_argument("outcome", choices=OUTCOMES)
    commands.add_parser("stop", help="stop the app and instrumentation")
    args = parser.parse_args()
    handlers = {
        "generate": lambda: generate(args.out),
        "install": lambda: install(args),
        "start": lambda: start(args),
        "outcome": lambda: set_outcome(args),
        "stop": lambda: stop(args),
    }
    handlers[args.command]()


if __name__ == "__main__":
    try:
        main()
    except subprocess.CalledProcessError as error:
        sys.exit(error.returncode)
