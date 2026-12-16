import contextlib
import copy
import io
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPTS = Path(__file__).parents[1] / "scripts"
sys.path.insert(0, str(SCRIPTS))

import build_presentation as presentation


class PresentationValidationTest(unittest.TestCase):
    def setUp(self):
        self.temp_dir = tempfile.TemporaryDirectory()
        self.audit_out = Path(self.temp_dir.name)
        (self.audit_out / "screens").mkdir()
        (self.audit_out / "logs").mkdir()
        (self.audit_out / "screens" / "case.png").write_bytes(b"\x89PNG\r\n\x1a\nfixture")
        (self.audit_out / "logs" / "case.txt").write_text("ok", encoding="utf-8")
        (self.audit_out / "logs" / "rerun.txt").write_text("ok", encoding="utf-8")
        self.data = {
            "app": "Break Bad Habits",
            "version": "5.0.10 (97)",
            "commit": "abc123",
            "base": "def456",
            "date": "16.12.2026",
            "verdict": "READY",
            "summary": "Основной сценарий проверен.",
            "changes": [{
                "kind": "fix",
                "title": "Исправление диалога",
                "why": "Кнопка была недоступна.",
                "what_changed": "Кнопка остаётся на экране.",
                "how_it_works": ["Диалог прокручивается при крупном шрифте."],
                "technical": ["Dialog.kt:20"],
                "screens": [{"file": "case.png", "caption": "Диалог с доступной кнопкой"}],
                "cases": [{
                    "id": "1.1",
                    "title": "Диалог при крупном шрифте",
                    "steps": ["Открыть диалог"],
                    "expected": "Кнопка видна.",
                    "actual": "Кнопка видна и нажимается.",
                    "device": "Телефон · русский · шрифт 200%",
                    "result": "PASS",
                    "screenshots": [{"file": "case.png", "caption": "Кнопка видна"}],
                }],
            }],
            "findings": [],
            "checks": [{
                "name": "Автопроверки кода",
                "result": "PASS",
                "details": "Все проверки прошли.",
            }],
            "unverified": [],
            "manual_steps": [],
            "store_notes": {
                "ru": "• Исправлен диалог.",
                "en": "• Fixed the dialog.",
                "max_chars": 500,
            },
        }
        self.evidence = {
            "cases": {
                "1.1": {
                    "commands": ["Открыт диалог при шрифте 200%"],
                    "artifacts": ["screens/case.png", "logs/case.txt"],
                },
            },
            "coverage": [{
                "change": "Исправление диалога",
                "dimension": "Крупный шрифт",
                "status": "COVERED",
                "cases": ["1.1"],
            }],
        }

    def tearDown(self):
        self.temp_dir.cleanup()

    def prepare(self, data=None, evidence=None):
        images = presentation.ImageStore(str(self.audit_out / "screens"))
        return presentation.validate_and_prepare(
            copy.deepcopy(data if data is not None else self.data),
            images,
            copy.deepcopy(evidence if evidence is not None else self.evidence),
            str(self.audit_out),
        ), images

    def mark_unverified(self):
        self.data["changes"][0]["cases"][0]["result"] = "UNVERIFIED"
        self.evidence["cases"] = {}
        self.evidence["coverage"] = [{
            "change": "Исправление диалога",
            "dimension": "Крупный шрифт",
            "status": "UNVERIFIED",
            "reason": "Нужен физический экран с увеличенным шрифтом",
        }]

    def assert_rejected(self, data=None, evidence=None, message=None):
        with contextlib.redirect_stderr(io.StringIO()) as stderr:
            with self.assertRaises(SystemExit):
                self.prepare(data, evidence)
        if message:
            self.assertIn(message, stderr.getvalue())

    def test_valid_presentation_is_russian_and_prioritizes_actions(self):
        data, images = self.prepare()
        data["unverified"] = ["Проверить покупку с тестовым аккаунтом."]
        html = presentation.build_html(data, images)
        for label in ["Scope ·", "Store notes ·", ">Unverified<", ">Copy</button>", "release-audit"]:
            self.assertNotIn(label, html)
        self.assertIn("Проверка перед релизом", html)
        self.assertIn("сценариев — 1", html)
        self.assertNotIn("проверенных сценариев", html)
        self.assertLess(html.index('data-title="Находки"'), html.index('data-title="Объём изменений"'))
        self.assertLess(html.index('data-title="Проверить руками"'), html.index('data-title="Объём изменений"'))
        self.assertIn("data:image/png;base64,", html)

    def test_ready_rejects_open_critical(self):
        self.data["findings"] = [{
            "id": "F1",
            "severity": "Critical",
            "area": "Интерфейс",
            "title": "Кнопка исчезает",
            "impact": "Действие недоступно.",
            "fix": "Исправить размеры.",
            "test": "Проверить компоновку при шрифте 200%.",
            "case_ids": ["1.1"],
            "check_names": [],
            "status": "open",
        }]
        self.assert_rejected(message="require BLOCKED")

    def test_ready_rejects_unverified_case(self):
        self.mark_unverified()
        self.assert_rejected(message="READY requires every changed case to pass")

    def test_failed_check_requires_blocked(self):
        self.data["verdict"] = "READY WITH RISKS"
        self.data["checks"][0]["result"] = "FAIL"
        self.data["findings"] = [{
            "id": "F1",
            "severity": "Major",
            "area": "Релиз",
            "title": "Проверки не проходят",
            "impact": "Сборка нельзя считать стабильной.",
            "fix": "Исправить причину падения проверки.",
            "test": "Повторить падающую проверку.",
            "case_ids": [],
            "check_names": ["Автопроверки кода"],
            "status": "open",
        }]
        self.assert_rejected(message="failed checks require BLOCKED")

    def test_required_metadata_and_store_notes(self):
        for key in ["version", "commit", "base", "date", "store_notes"]:
            data = copy.deepcopy(self.data)
            del data[key]
            self.assert_rejected(data=data, message="missing required field")

    def test_store_notes_use_shared_validator(self):
        self.data["store_notes"]["ru"] = "• Обновлён Compose."
        self.assert_rejected(message="internal/dev term")

    def test_executed_case_requires_existing_evidence(self):
        self.evidence["cases"] = {}
        self.assert_rejected(message="executed case requires an evidence entry")
        self.evidence["cases"]["1.1"] = {"artifacts": ["logs/missing.txt"]}
        self.assert_rejected(message="artifact not found")

    def test_flaky_case_requires_both_attempts(self):
        self.data["verdict"] = "READY WITH RISKS"
        self.data["changes"][0]["cases"][0]["result"] = "FLAKY"
        self.assert_rejected(message="rerun_artifacts")
        self.evidence["cases"]["1.1"]["rerun_artifacts"] = ["logs/rerun.txt"]
        self.data["findings"] = [{
            "id": "F1",
            "severity": "Major",
            "area": "Надёжность",
            "title": "Сценарий нестабилен",
            "impact": "Результат зависит от повторного запуска.",
            "fix": "Устранить гонку состояния.",
            "test": "Добавить повторяемый тест состояния.",
            "case_ids": ["1.1"],
            "check_names": [],
            "status": "open",
        }]
        self.prepare()

    def test_stale_evidence_and_duplicate_case_ids_are_rejected(self):
        self.evidence["cases"]["old"] = {"artifacts": ["logs/case.txt"]}
        self.assert_rejected(message="entries do not match")
        self.evidence["cases"].pop("old")
        duplicate = copy.deepcopy(self.data["changes"][0]["cases"][0])
        self.data["changes"][0]["cases"].append(duplicate)
        self.assert_rejected(message="duplicate case id")

    def test_scope_displays_unverified_count(self):
        self.data["verdict"] = "READY WITH RISKS"
        self.mark_unverified()
        data, images = self.prepare()
        html = presentation.build_html(data, images)
        self.assertIn("не проверено: 1", html)
        self.assertIn('<span class="count-pill unverified"><b>1</b>Не проверено</span>', html)

    def test_required_collections_and_stable_case_id(self):
        for key in ["findings", "checks", "unverified", "manual_steps"]:
            data = copy.deepcopy(self.data)
            del data[key]
            self.assert_rejected(data=data, message="missing required field")
        del self.data["changes"][0]["cases"][0]["id"]
        self.assert_rejected(message="changes[0].cases[0]: missing required field 'id'")

    def test_ready_major_rules_and_unverified_without_evidence(self):
        finding = {
            "id": "F1",
            "severity": "Major",
            "area": "Интерфейс",
            "title": "Заметная проблема",
            "impact": "Нарушен сценарий.",
            "fix": "Исправить поведение.",
            "test": "Добавить тест восстановления состояния.",
            "case_ids": ["1.1"],
            "check_names": [],
            "status": "open",
        }
        self.data["findings"] = [finding]
        self.assert_rejected(message="READY is incompatible")
        self.data["verdict"] = "READY WITH RISKS"
        self.prepare()
        self.data["findings"] = []
        self.mark_unverified()
        self.prepare()

    def test_artifact_paths_cannot_escape_audit_directory(self):
        for path in ["../outside.txt", "/tmp/outside.txt"]:
            evidence = copy.deepcopy(self.evidence)
            evidence["cases"]["1.1"]["artifacts"] = [path]
            self.assert_rejected(evidence=evidence)

    def test_unverified_case_cannot_claim_evidence(self):
        self.data["verdict"] = "READY WITH RISKS"
        self.mark_unverified()
        self.evidence["cases"]["1.1"] = {"artifacts": ["logs/case.txt"]}
        self.assert_rejected(message="UNVERIFIED case must not claim evidence")

    def test_coverage_requires_valid_rows_reasons_and_cases(self):
        self.evidence["coverage"] = []
        self.assert_rejected(message="expected a non-empty list")
        self.evidence["coverage"] = [{
            "change": "Исправление диалога",
            "dimension": "Крупный шрифт",
            "status": "COVERED",
            "cases": [],
        }]
        self.assert_rejected(message="COVERED requires case ids")
        self.evidence["coverage"][0]["cases"] = ["missing"]
        self.assert_rejected(message="unknown case id")
        self.evidence["coverage"][0]["status"] = "N/A"
        self.evidence["coverage"][0]["cases"] = []
        self.assert_rejected(message="missing required field 'reason'")
        self.evidence["coverage"][0]["reason"] = "Нет текстового поля"
        self.prepare()

    def test_coverage_rejects_cross_change_cases_duplicate_titles_and_bad_types(self):
        data = copy.deepcopy(self.data)
        evidence = copy.deepcopy(self.evidence)
        second = copy.deepcopy(data["changes"][0])
        second["title"] = "Другое изменение"
        second["cases"][0]["id"] = "2.1"
        data["changes"].append(second)
        evidence["cases"]["2.1"] = {"artifacts": ["logs/case.txt"]}
        evidence["coverage"].append({
            "change": "Другое изменение",
            "dimension": "Основной сценарий",
            "status": "COVERED",
            "cases": ["1.1"],
        })
        self.assert_rejected(data=data, evidence=evidence, message="belongs to change")
        second["title"] = "Исправление диалога"
        self.assert_rejected(data=data, evidence=evidence, message="titles must be unique")
        for key, value in [("change", []), ("status", {})]:
            evidence = copy.deepcopy(self.evidence)
            evidence["coverage"][0][key] = value
            self.assert_rejected(evidence=evidence)

    def test_fix_plan_requires_explicit_execution_and_contains_tasks(self):
        self.data["verdict"] = "BLOCKED"
        self.data["findings"] = [{
            "id": "F1",
            "severity": "Critical",
            "area": "Интерфейс",
            "title": "Кнопка исчезает",
            "impact": "Действие недоступно.",
            "fix": "Исправить компоновку.",
            "test": "Добавить тест компоновки при крупном шрифте.",
            "case_ids": ["1.1"],
            "check_names": [],
            "where": "Dialog.kt:20",
            "status": "open",
        }, {
            "id": "F2",
            "severity": "Minor",
            "area": "Интерфейс",
            "title": "Уже исправленная подпись",
            "impact": "Старый текст.",
            "fix": "Исправлено.",
            "test": "Тест подписи проходит.",
            "case_ids": [],
            "check_names": [],
            "status": "verified-fixed",
        }]
        data, images = self.prepare()
        plan = presentation.build_fix_plan(data)
        self.assertIn("только после явной команды пользователя", plan)
        self.assertIn("F1", plan)
        self.assertIn("Добавить тест компоновки", plan)
        self.assertIn("1.1 — Диалог при крупном шрифте", plan)
        self.assertIn("Не запускай полный `release-audit`", plan)
        self.assertNotIn("F2 ·", plan)
        html = presentation.build_html(data, images)
        self.assertIn('data-title="План исправления"', html)
        self.assertIn("Исполни план исправления из", html)
        self.assertIn("fix-plan.md", html)
        self.assertIn("1 открытая", html)
        self.assertLess(html.index('data-title="План исправления"'), html.index('data-title="Объём изменений"'))

    def test_finding_plan_fields_and_case_references_are_validated(self):
        finding = {
            "id": "F1",
            "severity": "Minor",
            "area": "Интерфейс",
            "title": "Подпись",
            "impact": "Текст неясен.",
            "fix": "Уточнить текст.",
            "test": "Проверить ресурсы.",
            "case_ids": [],
            "check_names": [],
            "status": "open",
        }
        self.data["findings"] = [finding]
        del finding["test"]
        self.assert_rejected(message="findings[0]: missing required field 'test'")
        finding["test"] = "Проверить ресурсы."
        finding["case_ids"] = ["missing"]
        self.assert_rejected(message="unknown case id")
        finding["case_ids"] = []
        del finding["check_names"]
        self.assert_rejected(message="missing required field 'check_names'")

    def test_failures_require_linked_open_findings(self):
        self.data["verdict"] = "READY WITH RISKS"
        self.data["changes"][0]["cases"][0]["result"] = "FAIL"
        self.assert_rejected(message="failed/flaky case 1.1 requires a linked open finding")
        self.data["changes"][0]["cases"][0]["result"] = "PASS"
        self.data["checks"][0]["result"] = "FAIL"
        self.assert_rejected(message="failed/flaky check Автопроверки кода requires a linked open finding")

    def test_fix_plan_preserves_execution_order_and_reproduction_details(self):
        self.data["verdict"] = "BLOCKED"
        self.data["findings"] = [{
            "id": "F1",
            "severity": "Minor",
            "area": "Интерфейс",
            "title": "Сначала подготовить общее исправление",
            "impact": "Это зависимость следующей задачи.",
            "fix": "Подготовить общую часть.",
            "test": "Добавить первый тест.",
            "case_ids": ["1.1"],
            "check_names": [],
            "status": "open",
        }, {
            "id": "F2",
            "severity": "Critical",
            "area": "Надёжность",
            "title": "Затем исправить основной дефект",
            "impact": "Основное действие недоступно.",
            "fix": "Исправить дефект после подготовки.",
            "test": "Добавить второй тест.",
            "case_ids": ["1.1"],
            "check_names": [],
            "status": "open",
        }]
        data, _ = self.prepare()
        plan = presentation.build_fix_plan(data)
        self.assertLess(plan.index("F1 ·"), plan.index("F2 ·"))
        self.assertIn("Устройство: Телефон · русский · шрифт 200%", plan)
        self.assertIn("Шаги: Открыть диалог", plan)
        self.assertIn("Результат до исправления: Кнопка видна и нажимается.", plan)
        self.assertTrue(Path(data["fix_plan_path"]).is_absolute())

    def test_example_case_ids_and_coverage_stay_aligned(self):
        assets = Path(__file__).parents[1] / "assets"
        import json
        data = json.loads((assets / "presentation-data.example.json").read_text(encoding="utf-8"))
        evidence = json.loads((assets / "evidence.example.json").read_text(encoding="utf-8"))
        case_ids = {
            case["id"] for change in data["changes"] for case in change["cases"]
        }
        self.assertEqual(set(evidence["cases"]), case_ids)
        for row in evidence["coverage"]:
            self.assertIn(row["change"], {change["title"] for change in data["changes"]})
            self.assertTrue(set(row.get("cases", [])).issubset(case_ids))
        for finding in data["findings"]:
            self.assertTrue(finding["test"])
            self.assertTrue(set(finding["case_ids"]).issubset(case_ids))
            self.assertTrue(set(finding["check_names"]).issubset(
                {check["name"] for check in data["checks"]}))


if __name__ == "__main__":
    unittest.main()
