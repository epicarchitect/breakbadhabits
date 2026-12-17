import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPTS = Path(__file__).parents[1] / "scripts"
sys.path.insert(0, str(SCRIPTS))

from store_notes_check import validate_pair


class StoreNotesTest(unittest.TestCase):
    def test_valid_pair_and_character_count(self):
        result = validate_pair("• Новая возможность.\r\n", "• New feature.\n", 500)
        self.assertTrue(result["ok"], result["errors"])
        self.assertEqual(result["ru"]["chars"], len("• Новая возможность."))
        self.assertEqual(result["en"]["bullets"], 1)

    def test_structure_must_match(self):
        result = validate_pair("• Первое\n• Второе", "• Only one", 500)
        self.assertFalse(result["ok"])
        self.assertTrue(any("structure" in error for error in result["errors"]))

    def test_limit_store_names_and_internal_terms_are_rejected(self):
        for ru, en in [
            ("• " + "а" * 499, "• Short"),
            ("• Обновление Google Play", "• Update"),
            ("• Обновлён Compose", "• Updated"),
        ]:
            result = validate_pair(ru, en, 500)
            self.assertFalse(result["ok"], (ru, en))

    def test_cli_returns_success_and_validation_failure(self):
        script = SCRIPTS / "store_notes_check.py"
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            ru = root / "ru.txt"
            en = root / "en.txt"
            ru.write_text("• Исправлен диалог.\n", encoding="utf-8")
            en.write_text("• Fixed the dialog.\n", encoding="utf-8")
            command = [sys.executable, str(script), "--ru", str(ru), "--en", str(en), "--json"]
            passed = subprocess.run(command, capture_output=True, text=True)
            self.assertEqual(passed.returncode, 0, passed.stderr)
            payload = json.loads(passed.stdout)
            self.assertTrue(payload["ok"])
            self.assertEqual(payload["ru"]["lines"], 1)
            human_command = command[:-1]
            human = subprocess.run(human_command, capture_output=True, text=True)
            self.assertEqual(human.returncode, 0, human.stderr)
            self.assertIn("Store notes check: OK", human.stdout)
            self.assertRegex(human.stdout, r"RU: \d+/500 chars, 1 line\(s\), 1 bullet\(s\)")
            self.assertIn("EN:", human.stdout)
            ru.write_text("• Первое\n• Второе\n", encoding="utf-8")
            failed = subprocess.run(command, capture_output=True, text=True)
            self.assertEqual(failed.returncode, 1, failed.stderr)
            self.assertFalse(json.loads(failed.stdout)["ok"])
            human_failed = subprocess.run(human_command, capture_output=True, text=True)
            self.assertEqual(human_failed.returncode, 1)
            self.assertIn("Store notes check: FAILED", human_failed.stdout)


if __name__ == "__main__":
    unittest.main()
