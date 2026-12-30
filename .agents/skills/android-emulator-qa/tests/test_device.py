import json
import os
import subprocess
import tempfile
import unittest
from pathlib import Path

DEVICE_SH = Path(__file__).resolve().parent.parent / "scripts" / "device.sh"

FAKE_ADB = r'''#!/usr/bin/env python3
import json
import os
import sys

root = os.environ["FAKE_ADB_ROOT"]
args = sys.argv[1:]
with open(os.path.join(root, "calls.log"), "a", encoding="utf-8") as log:
    log.write(" ".join(args) + "\n")
if len(args) >= 2 and args[0] == "-s":
    args = args[2:]
key = " ".join(args)
with open(os.path.join(root, "config.json"), encoding="utf-8") as f:
    cfg = json.load(f)
state_path = os.path.join(root, "state.json")
state = {}
if os.path.exists(state_path):
    with open(state_path, encoding="utf-8") as f:
        state = json.load(f)
if key in cfg.get("sequences", {}):
    seq = cfg["sequences"][key]
    index = state.get(key, 0)
    resp = seq[min(index, len(seq) - 1)]
    state[key] = index + 1
    with open(state_path, "w", encoding="utf-8") as f:
        json.dump(state, f)
elif key in cfg.get("responses", {}):
    resp = cfg["responses"][key]
else:
    sys.stderr.write("unhandled fake adb: " + key + "\n")
    sys.exit(99)
if resp.get("stderr"):
    sys.stderr.write(resp["stderr"])
if resp.get("stdout"):
    sys.stdout.write(resp["stdout"])
if resp.get("file"):
    with open(os.path.join(root, resp["file"]), "rb") as f:
        sys.stdout.buffer.write(f.read())
sys.exit(resp.get("code", 0))
'''

DISPLAY_ID = "4619827259835644672"
PNG_BYTES = b"\x89PNG\r\n\x1a\n" + b"\x00" * 2047


class DeviceScriptTest(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self._tmp.cleanup)
        self.root = Path(self._tmp.name)
        self.bin = self.root / "bin"
        self.bin.mkdir()
        self.adb = self.bin / "adb"
        self.adb.write_text(FAKE_ADB, encoding="utf-8")
        self.adb.chmod(0o755)
        sleep = self.bin / "sleep"
        sleep.write_text("#!/bin/sh\nexit 0\n", encoding="utf-8")
        sleep.chmod(0o755)
        (self.root / "shot.png").write_bytes(PNG_BYTES)
        self.device_script = str(DEVICE_SH)
        self.cwd = str(DEVICE_SH.parent)

    def configure(self, responses=None, sequences=None):
        (self.root / "config.json").write_text(
            json.dumps({"responses": responses or {}, "sequences": sequences or {}}),
            encoding="utf-8",
        )

    def device_env(self):
        env = os.environ.copy()
        env.update(
            {
                "ADB": str(self.adb),
                "ANDROID_HOME": str(self.root / "sdk"),
                "ANDROID_SDK_ROOT": str(self.root / "sdk"),
                "EMULATOR": str(self.root / "missing-emulator"),
                "AUDIT_OUT": str(self.root / "out"),
                "FAKE_ADB_ROOT": str(self.root),
                "PATH": str(self.bin) + os.pathsep + env.get("PATH", ""),
                "WAIT_BOOT_SECONDS": "4",
            }
        )
        for name in ("ANDROID_SERIAL", "PKG", "ACTIVITY"):
            env.pop(name, None)
        return env

    def run_device(self, *args, extra_env=None):
        env = self.device_env()
        if extra_env:
            env.update(extra_env)
        return subprocess.run(
            ["bash", self.device_script, *args],
            cwd=self.cwd,
            env=env,
            capture_output=True,
            text=True,
        )

    def calls(self):
        path = self.root / "calls.log"
        if not path.exists():
            return []
        return path.read_text(encoding="utf-8").splitlines()

    def assert_no_tmp_files(self, directory):
        if directory.exists():
            self.assertEqual(list(directory.glob("*.tmp.*")), [])

    def test_boot_waits_for_practical_readiness_on_connected_device(self):
        self.configure(
            responses={
                "devices": {"stdout": "List of devices attached\nemulator-5554\tdevice\n"},
                "shell getprop sys.boot_completed": {"stdout": "1\n"},
                "shell pm path android": {
                    "stdout": "package:/system/framework/framework-res.apk\n"
                },
                "shell am get-current-user": {"stdout": "0\n"},
                "shell dumpsys window": {
                    "stdout": "mCurrentFocus=Window{abc u0 com.android.launcher/.Launcher}\n"
                },
                "shell rm -f /sdcard/release_audit_ready.xml": {"stdout": ""},
                "shell settings put global window_animation_scale 1": {"stdout": ""},
                "shell settings put global transition_animation_scale 1": {"stdout": ""},
                "shell settings put global animator_duration_scale 1": {"stdout": ""},
                "shell wm dismiss-keyguard": {"stdout": ""},
            },
            sequences={
                "shell uiautomator dump /sdcard/release_audit_ready.xml": [
                    {"stdout": "ERROR: null root node returned by UiTestAutomationBridge.\n"},
                    {
                        "stdout": "UI hierarchy dumped to: "
                        "/sdcard/release_audit_ready.xml\n"
                    },
                ],
            },
        )

        result = self.run_device("boot")

        self.assertEqual(result.returncode, 0, result.stderr + result.stdout)
        self.assertIn("using connected emulator: emulator-5554", result.stdout)
        calls = self.calls()
        self.assertIn("shell pm path android", "\n".join(calls))
        self.assertIn("shell am get-current-user", "\n".join(calls))
        self.assertIn("shell dumpsys window", "\n".join(calls))
        dumps = [
            i for i, call in enumerate(calls) if "shell uiautomator dump" in call
        ]
        self.assertEqual(len(dumps), 2)
        settings = next(
            i
            for i, call in enumerate(calls)
            if "shell settings put global window_animation_scale 1" in call
        )
        self.assertLess(dumps[-1], settings)
        self.assertTrue(any("shell rm -f /sdcard/release_audit_ready.xml" in c for c in calls))

    def test_boot_connected_timeout_fails_without_launching_emulator(self):
        emulator = self.root / "missing-emulator"
        emulator.write_text(
            "#!/bin/sh\n"
            'echo "$*" >> "$FAKE_ADB_ROOT/emulator.log"\n'
            'if [ "$1" = "-list-avds" ]; then echo Pixel_7_Concept; fi\n'
            "exit 0\n",
            encoding="utf-8",
        )
        emulator.chmod(0o755)
        self.configure(
            responses={
                "devices": {"stdout": "List of devices attached\nemulator-5554\tdevice\n"},
                "shell getprop sys.boot_completed": {"stdout": "1\n"},
                "shell pm path android": {"stdout": ""},
            }
        )

        result = self.run_device("boot")

        self.assertNotEqual(result.returncode, 0)
        self.assertIn("connected emulator emulator-5554", result.stderr)
        self.assertIn("last check: package manager", result.stderr)
        self.assertFalse((self.root / "emulator.log").exists())

    def test_fresh_boot_selects_new_emulator_serial_not_preexisting_device(self):
        emulator = self.root / "missing-emulator"
        emulator.write_text(
            "#!/bin/sh\n"
            'if [ "$1" = "-list-avds" ]; then echo Pixel_7_Concept; exit 0; fi\n'
            'echo "$*" > "$FAKE_ADB_ROOT/emulator.started"\n'
            "exit 0\n",
            encoding="utf-8",
        )
        emulator.chmod(0o755)
        sleep = self.bin / "sleep"
        sleep.write_text(
            "#!/bin/sh\n"
            "i=0\n"
            'while [ ! -f "$FAKE_ADB_ROOT/emulator.started" ] && [ "$i" -lt 100 ]; do\n'
            "  /bin/sleep 0.01\n"
            "  i=$((i + 1))\n"
            "done\n"
            "exit 0\n",
            encoding="utf-8",
        )
        sleep.chmod(0o755)
        before = (
            "List of devices attached\n"
            "emulator-5554\toffline\n"
            "OTHER123\toffline\n"
        )
        race = (
            "List of devices attached\n"
            "emulator-5554\tdevice\n"
            "OTHER123\tdevice\n"
        )
        after = (
            "List of devices attached\n"
            "emulator-5554\tdevice\n"
            "OTHER123\tdevice\n"
            "emulator-5556\tdevice\n"
        )
        self.configure(
            responses={
                "shell getprop sys.boot_completed": {"stdout": "1\n"},
                "shell pm path android": {
                    "stdout": "package:/system/framework/framework-res.apk\n"
                },
                "shell am get-current-user": {"stdout": "0\n"},
                "shell dumpsys window": {
                    "stdout": "mCurrentFocus=Window{abc u0 com.android.launcher/.Launcher}\n"
                },
                "shell uiautomator dump /sdcard/release_audit_ready.xml": {
                    "stdout": "UI hierarchy dumped to: /sdcard/release_audit_ready.xml\n"
                },
                "shell rm -f /sdcard/release_audit_ready.xml": {"stdout": ""},
                "shell settings put global window_animation_scale 1": {"stdout": ""},
                "shell settings put global transition_animation_scale 1": {"stdout": ""},
                "shell settings put global animator_duration_scale 1": {"stdout": ""},
                "shell wm dismiss-keyguard": {"stdout": ""},
            },
            sequences={
                "devices": [
                    {"stdout": before},
                    {"stdout": before},
                    {"stdout": race},
                    {"stdout": after},
                ]
            },
        )

        result = self.run_device("boot", "Pixel_7_Concept")

        self.assertEqual(result.returncode, 0, result.stderr + result.stdout)
        self.assertIn("booted emulator-5556", result.stdout)
        started = self.root / "emulator.started"
        self.assertTrue(started.exists())
        self.assertIn("-avd Pixel_7_Concept", started.read_text(encoding="utf-8"))
        calls = self.calls()
        self.assertTrue(
            any("-s emulator-5556 shell getprop sys.boot_completed" in c for c in calls)
        )
        self.assertFalse(any("-s emulator-5554" in c for c in calls))
        self.assertFalse(any("-s OTHER123" in c for c in calls))

    def test_boot_ignores_connected_physical_device_and_launches_emulator(self):
        emulator = self.root / "missing-emulator"
        emulator.write_text(
            "#!/bin/sh\n"
            'if [ "$1" = "-list-avds" ]; then echo Pixel_7_Concept; exit 0; fi\n'
            'echo "$*" > "$FAKE_ADB_ROOT/emulator.started"\n'
            "exit 0\n",
            encoding="utf-8",
        )
        emulator.chmod(0o755)
        sleep = self.bin / "sleep"
        sleep.write_text(
            "#!/bin/sh\n"
            "i=0\n"
            'while [ ! -f "$FAKE_ADB_ROOT/emulator.started" ] && [ "$i" -lt 100 ]; do\n'
            "  /bin/sleep 0.01\n"
            "  i=$((i + 1))\n"
            "done\n"
            "exit 0\n",
            encoding="utf-8",
        )
        sleep.chmod(0o755)
        physical = "List of devices attached\nf0bbbea9\tdevice\n"
        with_emulator = physical + "emulator-5556\tdevice\n"
        self.configure(
            responses={
                "shell getprop sys.boot_completed": {"stdout": "1\n"},
                "shell pm path android": {
                    "stdout": "package:/system/framework/framework-res.apk\n"
                },
                "shell am get-current-user": {"stdout": "0\n"},
                "shell dumpsys window": {
                    "stdout": "mCurrentFocus=Window{abc u0 com.android.launcher/.Launcher}\n"
                },
                "shell uiautomator dump /sdcard/release_audit_ready.xml": {
                    "stdout": "UI hierarchy dumped to: /sdcard/release_audit_ready.xml\n"
                },
                "shell rm -f /sdcard/release_audit_ready.xml": {"stdout": ""},
                "shell settings put global window_animation_scale 1": {"stdout": ""},
                "shell settings put global transition_animation_scale 1": {"stdout": ""},
                "shell settings put global animator_duration_scale 1": {"stdout": ""},
                "shell wm dismiss-keyguard": {"stdout": ""},
            },
            sequences={
                "devices": [
                    {"stdout": physical},
                    {"stdout": physical},
                    {"stdout": with_emulator},
                ]
            },
        )

        result = self.run_device("boot", "Pixel_7_Concept")

        self.assertEqual(result.returncode, 0, result.stderr + result.stdout)
        self.assertIn("booted emulator-5556", result.stdout)
        self.assertTrue((self.root / "emulator.started").exists())
        calls = self.calls()
        self.assertFalse(any("-s f0bbbea9" in c for c in calls))
        self.assertTrue(any("-s emulator-5556 shell settings put global window_animation_scale 1" in c for c in calls))

    def test_no_emulator_does_not_fall_back_to_physical_device(self):
        self.configure(
            responses={
                "devices": {"stdout": "List of devices attached\nf0bbbea9\tdevice\n"},
            }
        )

        result = self.run_device("status")

        self.assertNotEqual(result.returncode, 0)
        self.assertIn("no connected emulator", result.stderr)
        self.assertFalse(any("-s f0bbbea9" in c for c in self.calls()))

    def test_boot_rejects_non_emulator_android_serial(self):
        self.configure(
            responses={
                "devices": {"stdout": "List of devices attached\nf0bbbea9\tdevice\n"},
            }
        )

        result = self.run_device("boot", extra_env={"ANDROID_SERIAL": "f0bbbea9"})

        self.assertNotEqual(result.returncode, 0)
        self.assertIn("refusing non-emulator ANDROID_SERIAL", result.stderr)
        self.assertEqual(self.calls(), [])

    def test_screenshot_selects_physical_display_and_writes_valid_png(self):
        self.configure(
            responses={
                "devices": {"stdout": "List of devices attached\nemulator-5554\tdevice\n"},
                "shell screencap -h": {
                    "stdout": "usage: screencap [-hp] [-d display-id] [FILENAME]\n"
                    "   -d: specify the physical display ID to capture (default: current)\n"
                },
                "shell dumpsys SurfaceFlinger --display-id": {
                    "stdout": f"Display {DISPLAY_ID} (HWC display 0): port=0 pnpId=GGL\n"
                },
                f"exec-out screencap -p -d {DISPLAY_ID}": {"file": "shot.png"},
            }
        )

        result = self.run_device("screenshot", "fold-home")

        self.assertEqual(result.returncode, 0, result.stderr + result.stdout)
        path = self.root / "out" / "screens" / "fold-home.png"
        self.assertEqual(path.read_bytes(), PNG_BYTES)
        self.assertIn(f"display {DISPLAY_ID}", result.stdout)
        self.assert_no_tmp_files(path.parent)
        capture_calls = [c for c in self.calls() if "exec-out screencap" in c]
        self.assertEqual(
            capture_calls,
            [f"-s emulator-5554 exec-out screencap -p -d {DISPLAY_ID}"],
        )

    def test_screenshot_invalid_png_or_failed_capture_leaves_no_final_artifact(self):
        self.configure(
            responses={
                "devices": {"stdout": "List of devices attached\nemulator-5554\tdevice\n"},
                "shell screencap -h": {
                    "stdout": "usage: screencap [-hp] [-d display-id] [FILENAME]\n"
                },
                "shell dumpsys SurfaceFlinger --display-id": {
                    "stdout": f"Display {DISPLAY_ID} (HWC display 0): port=0\n"
                },
            },
            sequences={
                f"exec-out screencap -p -d {DISPLAY_ID}": [
                    {"stdout": "warning: display capture failed\n", "code": 0},
                    {"stderr": "adb: device offline\n", "code": 1},
                ],
            },
        )

        screens = self.root / "out" / "screens"

        invalid = self.run_device("screenshot", "bad-png")
        self.assertNotEqual(invalid.returncode, 0)
        self.assertIn("not a valid PNG", invalid.stderr)
        self.assertFalse((screens / "bad-png.png").exists())
        self.assert_no_tmp_files(screens)

        failed = self.run_device("screenshot", "failed-capture")
        self.assertNotEqual(failed.returncode, 0)
        self.assertIn("screencap failed", failed.stderr)
        self.assertFalse((screens / "failed-capture.png").exists())
        self.assert_no_tmp_files(screens)

    def test_screenshot_unresolved_physical_display_id_fails_explicitly(self):
        self.configure(
            responses={
                "devices": {"stdout": "List of devices attached\nemulator-5554\tdevice\n"},
                "shell screencap -h": {
                    "stdout": "usage: screencap [-hp] [-d display-id] [FILENAME]\n"
                },
                "shell dumpsys SurfaceFlinger --display-id": {
                    "stdout": "No physical displays reported\n"
                },
            }
        )

        result = self.run_device("screenshot", "no-display")

        self.assertNotEqual(result.returncode, 0)
        self.assertIn("could not resolve physical display id", result.stderr)
        screens = self.root / "out" / "screens"
        self.assertFalse((screens / "no-display.png").exists())
        self.assert_no_tmp_files(screens)
        self.assertFalse(any("exec-out screencap" in c for c in self.calls()))

    def test_status_includes_airplane_mode(self):
        self.configure(
            responses={
                "devices": {"stdout": "List of devices attached\nemulator-5554\tdevice\n"},
                "shell dumpsys activity activities": {
                    "stdout": "topResumedActivity=ActivityRecord{1 u0 "
                    "kolmachikhin.alexander.breakbadhabits/.MainActivity}\n"
                },
                "shell settings get system font_scale": {"stdout": "1.5\n"},
                "shell cmd locale get-app-locales kolmachikhin.alexander.breakbadhabits": {
                    "stdout": "kolmachikhin.alexander.breakbadhabits=[ru]\n"
                },
                "shell cmd connectivity airplane-mode": {"stdout": "enabled\n"},
                "shell wm user-rotation": {"stdout": "user-rotation lock 0\n"},
                "shell dumpsys input_method": {"stdout": "mInputShown=true\n"},
                "shell wm size": {"stdout": "Physical size: 1080x2400\n"},
                "shell wm density": {"stdout": "Physical density: 420\n"},
            }
        )

        result = self.run_device("status")

        self.assertEqual(result.returncode, 0, result.stderr + result.stdout)
        lines = result.stdout.splitlines()
        self.assertIn("network: airplane-mode=enabled", lines)
        self.assertIn("font_scale: 1.5", lines)
        self.assertIn("display: Physical size: 1080x2400 / Physical density: 420", lines)


if __name__ == "__main__":
    unittest.main()
