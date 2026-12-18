import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace
from unittest import mock

SCRIPTS = Path(__file__).resolve().parent.parent / "scripts"
sys.path.insert(0, str(SCRIPTS))

import premium_mock


class PremiumMockTest(unittest.TestCase):
    def test_generate_creates_external_android_test_source_and_init_script(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            destination = Path(temp_dir) / "premium-mock"
            init_script = premium_mock.generate(destination)
            source = destination / "src" / "epicarchitect" / "breakbadhabits" / "qa" / premium_mock.ASSET.name
            self.assertEqual(source.read_text(encoding="utf-8"), premium_mock.ASSET.read_text(encoding="utf-8"))
            init_text = init_script.read_text(encoding="utf-8")
            self.assertIn("sourceSets.getByName('androidTest').kotlin.srcDir", init_text)
            self.assertIn(premium_mock.RUNNER, init_text)
            self.assertIn(str(source.parent.parent.parent.parent.parent), init_text)

    def test_each_start_resets_previous_outcome_before_launching_ui(self):
        source = premium_mock.ASSET.read_text(encoding="utf-8")
        reset = 'File(app.filesDir, "qa-premium-purchase").writeText(purchaseOutcome)'
        self.assertIn(reset, source)
        self.assertLess(source.index(reset), source.index("ready.countDown()"))
        self.assertLess(source.index(reset), source.index("startActivitySync(intent)"))

    def test_start_sets_state_and_outcome_without_waiting_on_instrumentation_process(self):
        args = SimpleNamespace(serial="emulator-5554", state="active", outcome="pending")
        with mock.patch.object(premium_mock, "run") as run, mock.patch.object(
            premium_mock, "wait_for_app"
        ) as wait:
            premium_mock.start(args)
        instrument = next(call.args[0] for call in run.call_args_list if "instrument" in call.args[0])
        self.assertNotIn("-w", instrument)
        self.assertEqual(instrument[instrument.index("premiumState") + 1], "active")
        self.assertEqual(instrument[instrument.index("purchaseOutcome") + 1], "pending")
        wait.assert_called_once_with("emulator-5554")

    def test_outcome_writes_only_selected_mode_to_app_private_control_file(self):
        args = SimpleNamespace(serial="emulator-5554", outcome="cancelled")
        with mock.patch.object(premium_mock, "run") as run:
            premium_mock.set_outcome(args)
        command = run.call_args.args[0]
        self.assertEqual(command[:4], [premium_mock.adb_path(), "-s", "emulator-5554", "shell"])
        self.assertIn("run-as " + premium_mock.PKG, command[-1])
        self.assertIn("'cancelled'", command[-1])
        self.assertIn("files/qa-premium-purchase", command[-1])

    def test_wait_for_app_requires_real_foreground_activity(self):
        responses = [
            "topResumedActivity=ActivityRecord{1 u0 com.android.launcher/.Launcher}\n",
            "topResumedActivity=ActivityRecord{2 u0 " + premium_mock.PKG + "/.MainActivity}\n",
        ]
        with mock.patch.object(premium_mock, "output", side_effect=responses), mock.patch.object(
            premium_mock.time, "sleep"
        ) as sleep:
            premium_mock.wait_for_app("emulator-5554")
        sleep.assert_called_once()

    def test_wait_for_app_fails_explicitly_when_another_activity_remains_visible(self):
        with mock.patch.object(
            premium_mock, "output", return_value="topResumedActivity=other/.Activity\n"
        ), mock.patch.object(premium_mock.time, "monotonic", side_effect=[0, 0, 46]), self.assertRaisesRegex(
            SystemExit, "MainActivity did not become visible"
        ):
            premium_mock.wait_for_app("emulator-5554")

    def test_subprocess_failures_keep_their_nonzero_exit_code(self):
        with mock.patch.object(subprocess, "run", side_effect=subprocess.CalledProcessError(7, ["adb"])):
            with self.assertRaises(subprocess.CalledProcessError) as raised:
                premium_mock.run(["adb", "devices"])
        self.assertEqual(raised.exception.returncode, 7)


if __name__ == "__main__":
    unittest.main()
