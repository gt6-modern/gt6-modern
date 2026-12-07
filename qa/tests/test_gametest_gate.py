#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
"""Unit tests for qa/gametest_gate.py (stdlib only, no Gradle invocation)."""

from __future__ import annotations

import io
import json
import os
import stat
import sys
import tempfile
import textwrap
import unittest
from contextlib import redirect_stderr, redirect_stdout

HERE = os.path.dirname(os.path.abspath(__file__))
QA_DIR = os.path.dirname(HERE)
if QA_DIR not in sys.path:
    sys.path.insert(0, QA_DIR)

import gametest_gate as gate  # noqa: E402

# tempfile.mkdtemp creates its directory with mode 0o700, and the sandbox this suite is developed
# in refuses both to create files inside such a directory and to chmod it wider - every fixture
# became a PermissionError and the suite could not run at all. Fixtures are therefore created with
# a plain makedirs inside the checkout (`.tmp-test/` is gitignored). Nothing the tests assert
# depends on where or how the directory was made.
FIXTURE_ROOT = os.path.join(os.path.dirname(QA_DIR), ".tmp-test")
os.makedirs(FIXTURE_ROOT, exist_ok=True)
tempfile.tempdir = FIXTURE_ROOT

_ORIGINAL_MKDTEMP = tempfile.mkdtemp


def _plain_mkdtemp(suffix=None, prefix=None, dir=None):
    """mkdtemp, but created with a plain (writable) mode instead of 0o700."""
    name = os.path.join(
        dir or tempfile.gettempdir(),
        (prefix or "tmp") + next(tempfile._get_candidate_names()) + (suffix or ""),
    )
    os.makedirs(name)
    return name


# TemporaryDirectory resolves mkdtemp from the tempfile module globals, so patching the function
# reaches both it and any direct caller.
tempfile.mkdtemp = _plain_mkdtemp

CAPTURED_AT = "2026-09-29T00:00:00Z"


def write(path: str, text: str) -> None:
    with open(path, "w", encoding="utf-8") as handle:
        handle.write(text)


def make_report(dir: str, discovered: str, results: str, complete: bool = True) -> str:
    write(os.path.join(dir, gate.DISCOVERED_FILE), discovered)
    write(os.path.join(dir, gate.RESULTS_FILE), results)
    if complete:
        write(os.path.join(dir, gate.COMPLETE_MARKER), "ok\n")
    return dir


def results_xml(testcases: list[tuple[str, str, str]]) -> str:
    body = []
    for name, status, message in testcases:
        if status == "failed":
            body.append(f'<testcase name="{name}"><failure message="{message}"/></testcase>')
        elif status == "skipped":
            body.append(f'<testcase name="{name}"><skipped message="{message}"/></testcase>')
        else:
            body.append(f'<testcase name="{name}"/>')
    return '<?xml version="1.0"?><testsuite>' + "".join(body) + "</testsuite>"


def valid_summary(status="complete", tests=None, errors=None, exit_code=None):
    tests = tests if tests is not None else [test_entry("alpha", "passed")]
    if exit_code is None:
        exit_code = gate.expected_exit_code(tests)
    return {
        "schema_version": gate.SCHEMA_VERSION,
        "kind": "gametest-summary",
        "captured_at": CAPTURED_AT,
        "git_revision": "0" * 40,
        "report_dir": "/tmp/report",
        "command": ["gradlew", ":neoforge:runGameTest"],
        "timed_out": False,
        "duration_seconds": 1.0,
        "exit_code": exit_code,
        "status": status,
        "errors": errors or [],
        "tests": tests,
        "console": console_summary(
            len(tests),
            sum(1 for t in tests if t["status"] == "failed" and t["required"]),
            sum(1 for t in tests if t["required"]),
        ),
    }


def write_summary(path: str, summary: dict) -> str:
    with open(path, "w", encoding="utf-8") as handle:
        json.dump(summary, handle)
    return path


def test_entry(tid: str, status: str, message: str = "", required: bool = True) -> dict:
    return {"id": tid, "required": required, "status": status, "message": message}


PROTOCOL_PREFIX = "[01:00:00] [Server thread/INFO] [minecraft/GameTestServer]: "


def console_summary(total: int, required_failures: int, required_count: int) -> str:
    """Native GameTestServer completion console lines for a run.

    Vanilla prefixes each line with a Log4j pattern; the misleading text
    'All N required tests passed :)' actually reports getTotalCount(), so the
    expected N is always the native test total.
    """
    lines = [
        PROTOCOL_PREFIX
        + f"========= {total} GAME TESTS COMPLETE IN 1.000s ======================",
    ]
    if required_failures:
        lines.append(PROTOCOL_PREFIX + f"{required_failures} required tests failed :(")
    else:
        lines.append(PROTOCOL_PREFIX + f"All {total} required tests passed :)")
    lines.append(PROTOCOL_PREFIX + "0 optional tests failed")
    lines.append(PROTOCOL_PREFIX + "============================================================")
    return "\n".join(lines) + "\n"


class ParseDiscoveredTests(unittest.TestCase):
    def test_duplicate_discovered_id_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, gate.DISCOVERED_FILE)
            write(path, "alpha\t1\nalpha\t1\n")
            with self.assertRaises(ValueError):
                gate.parse_discovered(path)

    def test_empty_discovered_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, gate.DISCOVERED_FILE)
            write(path, "")
            with self.assertRaises(ValueError):
                gate.parse_discovered(path)

    def test_malformed_flag_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, gate.DISCOVERED_FILE)
            write(path, "alpha\tmaybe\n")
            with self.assertRaises(ValueError):
                gate.parse_discovered(path)

    def test_extra_columns_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, gate.DISCOVERED_FILE)
            write(path, "alpha\t1\textra\n")
            with self.assertRaises(ValueError):
                gate.parse_discovered(path)

    def test_required_flag_parsed(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, gate.DISCOVERED_FILE)
            write(path, "alpha\t1\nbeta\t0\n")
            rows = gate.parse_discovered(path)
            self.assertEqual(rows, [("alpha", True), ("beta", False)])


class ParseResultsTests(unittest.TestCase):
    def test_duplicate_testcase_name_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, gate.RESULTS_FILE)
            write(path, results_xml([("alpha", "passed", ""), ("alpha", "passed", "")]))
            with self.assertRaises(ValueError):
                gate.parse_results(path)

    def test_truncated_xml_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, gate.RESULTS_FILE)
            write(path, "<?xml version=\"1.0\"?><testsuite><testcase name=\"a\"")
            with self.assertRaises(ValueError):
                gate.parse_results(path)

    def test_conflicting_terminal_tags_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, gate.RESULTS_FILE)
            write(
                path,
                '<?xml version="1.0"?><testsuite><testcase name="a">'
                "<failure message=\"x\"/><skipped/></testcase></testsuite>",
            )
            with self.assertRaises(ValueError):
                gate.parse_results(path)

    def test_empty_results_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, gate.RESULTS_FILE)
            write(path, '<?xml version="1.0"?><testsuite></testsuite>')
            with self.assertRaises(ValueError):
                gate.parse_results(path)

    def test_testsuites_wrapper_supported(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, gate.RESULTS_FILE)
            write(
                path,
                '<?xml version="1.0"?><testsuites><testsuite>'
                '<testcase name="a"/></testsuite></testsuites>',
            )
            records = gate.parse_results(path)
            self.assertEqual(records, [{"id": "a", "observed": "passed", "message": ""}])

    def test_unknown_root_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, gate.RESULTS_FILE)
            write(path, '<?xml version="1.0"?><something/>')
            with self.assertRaises(ValueError):
                gate.parse_results(path)


class ValidateRunTests(unittest.TestCase):
    def test_nested_vanilla_testsuites_parse(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, gate.RESULTS_FILE)
            write(
                path,
                '<?xml version="1.0"?><testsuites><testsuite><testsuite>'
                '<testcase name="a"/></testsuite></testsuite></testsuites>',
            )
            records = gate.parse_results(path)
            self.assertEqual(records, [{"id": "a", "observed": "passed", "message": ""}])

    def test_missing_marker_invalid(self):
        with tempfile.TemporaryDirectory() as tmp:
            make_report(tmp, "alpha\t1\n", results_xml([("alpha", "passed", "")]), complete=False)
            result = gate.validate_run(tmp)
            self.assertFalse(result["complete"])
            self.assertTrue(any("marker" in e for e in result["errors"]))

    def test_missing_result_for_registered_test_invalid(self):
        with tempfile.TemporaryDirectory() as tmp:
            make_report(tmp, "alpha\t1\nbeta\t1\n", results_xml([("alpha", "passed", "")]))
            result = gate.validate_run(tmp)
            self.assertFalse(result["complete"])
            self.assertTrue(any("beta" in e for e in result["errors"]))

    def test_extra_result_invalid(self):
        with tempfile.TemporaryDirectory() as tmp:
            make_report(tmp, "alpha\t1\n", results_xml([("alpha", "passed", ""), ("ghost", "passed", "")]))
            result = gate.validate_run(tmp)
            self.assertFalse(result["complete"])
            self.assertTrue(any("ghost" in e for e in result["errors"]))

    def test_complete_with_required_failure(self):
        with tempfile.TemporaryDirectory() as tmp:
            make_report(tmp, "alpha\t1\n", results_xml([("alpha", "failed", "boom")]))
            result = gate.validate_run(tmp)
            self.assertTrue(result["complete"])
            self.assertEqual(len(result["required_failures"]), 1)

    def test_optional_skip_recorded_as_optional_failure(self):
        with tempfile.TemporaryDirectory() as tmp:
            make_report(tmp, "alpha\t0\n", results_xml([("alpha", "skipped", "why")]))
            result = gate.validate_run(tmp)
            self.assertTrue(result["complete"])
            self.assertEqual(result["tests"][0]["status"], "failed")
            self.assertFalse(result["tests"][0]["required"])
            self.assertEqual(result["tests"][0]["message"], "why")
            self.assertEqual(result["required_failures"], [])

    def test_skipped_required_test_invalid(self):
        with tempfile.TemporaryDirectory() as tmp:
            make_report(tmp, "alpha\t1\n", results_xml([("alpha", "skipped", "why")]))
            result = gate.validate_run(tmp)
            self.assertFalse(result["complete"])


class ValidateSummaryTests(unittest.TestCase):
    def test_corrupt_schema_rejected(self):
        with self.assertRaises(ValueError):
            gate.validate_summary({"schema_version": 999, "kind": "gametest-summary"})

    def test_corrupt_status_rejected(self):
        bad = valid_summary(status="greenish")
        with self.assertRaises(ValueError):
            gate.validate_summary(bad)

    def test_bad_timestamp_rejected(self):
        bad = valid_summary()
        bad["captured_at"] = "not-a-timestamp"
        with self.assertRaises(ValueError):
            gate.validate_summary(bad)

    def test_bad_required_type_rejected(self):
        bad = valid_summary(tests=[{"id": "a", "required": "yes", "status": "passed", "message": ""}])
        with self.assertRaises(ValueError):
            gate.validate_summary(bad)

    def test_bad_exit_code_type_rejected(self):
        bad = valid_summary()
        bad["exit_code"] = True
        with self.assertRaises(ValueError):
            gate.validate_summary(bad)

    def test_empty_tests_rejected(self):
        bad = valid_summary(tests=[])
        with self.assertRaises(ValueError):
            gate.validate_summary(bad)

    def test_duplicate_test_id_rejected(self):
        bad = valid_summary(tests=[test_entry("a", "passed"), test_entry("a", "passed")])
        with self.assertRaises(ValueError):
            gate.validate_summary(bad)

    def test_passed_with_message_rejected(self):
        bad = valid_summary(tests=[test_entry("a", "passed", "oops")])
        with self.assertRaises(ValueError):
            gate.validate_summary(bad)

    def test_require_complete_actual_rejects_incomplete(self):
        bad = valid_summary(status="incomplete")
        with self.assertRaises(ValueError):
            gate.require_complete_actual(bad, "actual")

    def test_require_complete_actual_rejects_exit_mismatch(self):
        bad = valid_summary(tests=[test_entry("a", "failed", "boom")], exit_code=0)
        with self.assertRaises(ValueError):
            gate.require_complete_actual(bad, "actual")

    def test_require_complete_actual_rejects_signal(self):
        bad = valid_summary(exit_code=-9)
        with self.assertRaises(ValueError):
            gate.require_complete_actual(bad, "actual")

    def test_require_complete_actual_rejects_timed_out(self):
        bad = valid_summary()
        bad["timed_out"] = True
        with self.assertRaises(ValueError):
            gate.require_complete_actual(bad, "actual")


class MixedRequiredOptionalTests(unittest.TestCase):
    """Public-API regressions for mixed required/optional manifests.

    Minecraft 1.21.1 GameTestServer logs getTotalCount() on the
    'All N required tests passed :)' line even when optional tests exist, so
    that N is the native total, not the required count.
    """

    def _mixed_tests(self, optional_status: str, optional_message: str = "") -> list[dict]:
        optional_message = optional_message or ("opt" if optional_status == "failed" else "")
        return [
            test_entry("req", "passed", required=True),
            test_entry("opt", optional_status, optional_message, required=False),
        ]

    def _mixed_console(self, optional_failure_count: int) -> str:
        lines = [
            PROTOCOL_PREFIX
            + "========= 2 GAME TESTS COMPLETE IN 1.000s ======================",
            PROTOCOL_PREFIX + "All 2 required tests passed :)",
            PROTOCOL_PREFIX + f"{optional_failure_count} optional tests failed",
            PROTOCOL_PREFIX + "============================================================",
        ]
        return "\n".join(lines) + "\n"

    def test_mixed_required_and_optional_pass_accepted(self):
        summary = valid_summary(
            tests=self._mixed_tests("passed"),
            exit_code=0,
        )
        summary["console"] = self._mixed_console(0)
        gate.validate_summary(summary)
        gate.require_complete_actual(summary, "actual")

    def test_mixed_required_pass_optional_fail_accepted(self):
        summary = valid_summary(
            tests=self._mixed_tests("failed"),
            exit_code=0,
        )
        summary["console"] = self._mixed_console(1)
        gate.validate_summary(summary)
        gate.require_complete_actual(summary, "actual")

    def test_green_count_one_on_mixed_manifest_rejected(self):
        summary = valid_summary(tests=self._mixed_tests("passed"), exit_code=0)
        green_one = [
            PROTOCOL_PREFIX
            + "========= 2 GAME TESTS COMPLETE IN 1.000s ======================",
            PROTOCOL_PREFIX + "All 1 required tests passed :)",
            PROTOCOL_PREFIX + "0 optional tests failed",
            PROTOCOL_PREFIX + "============================================================",
        ]
        summary["console"] = "\n".join(green_one) + "\n"
        with self.assertRaises(ValueError):
            gate.require_complete_actual(summary, "actual")


class CompareTests(unittest.TestCase):
    def _write_pair(self, tmp, actual, baseline):
        return (
            write_summary(os.path.join(tmp, "actual.json"), actual),
            write_summary(os.path.join(tmp, "baseline.json"), baseline),
        )

    def _run_compare(self, actual, baseline):
        with tempfile.TemporaryDirectory() as tmp:
            ap, bp = self._write_pair(tmp, actual, baseline)
            buf = io.StringIO()
            with redirect_stdout(buf), redirect_stderr(io.StringIO()):
                code = gate.main(["compare", "--actual", ap, "--baseline", bp])
            return code, buf.getvalue()

    def test_same_count_replacement_fails(self):
        baseline = valid_summary(tests=[test_entry("alpha", "failed", "boom")], exit_code=1)
        actual = valid_summary(tests=[test_entry("beta", "failed", "boom")], exit_code=1)
        code, _ = self._run_compare(actual, baseline)
        self.assertEqual(code, 1)

    def test_changed_message_fails(self):
        baseline = valid_summary(tests=[test_entry("alpha", "failed", "boom")], exit_code=1)
        actual = valid_summary(tests=[test_entry("alpha", "failed", "different")], exit_code=1)
        code, _ = self._run_compare(actual, baseline)
        self.assertEqual(code, 1)

    def test_missing_failed_id_reported_not_fixed(self):
        baseline = valid_summary(tests=[test_entry("alpha", "failed", "boom")], exit_code=1)
        actual = valid_summary(tests=[test_entry("beta", "passed")], exit_code=0)
        code, out = self._run_compare(actual, baseline)
        payload = json.loads(out)
        self.assertEqual(code, 1)
        self.assertIn("alpha", payload["missing_baseline_ids"])
        self.assertNotIn("alpha", payload["fixed_failures"])

    def test_native_origin_prefix_ignored_for_identical_assertion(self):
        baseline = valid_summary(
            tests=[test_entry("alpha", "failed", "(1, 2, 3) boom")], exit_code=1
        )
        actual = valid_summary(
            tests=[test_entry("alpha", "failed", "(9, 8, 7) boom")], exit_code=1
        )
        code, out = self._run_compare(actual, baseline)
        self.assertEqual(code, 0)
        self.assertEqual(json.loads(out)["changed_failures"], [])

    def test_changed_assertion_after_prefix_is_changed_failure(self):
        baseline = valid_summary(
            tests=[test_entry("alpha", "failed", "(1, 2, 3) boom")], exit_code=1
        )
        actual = valid_summary(
            tests=[test_entry("alpha", "failed", "(9, 8, 7) different")], exit_code=1
        )
        code, out = self._run_compare(actual, baseline)
        self.assertEqual(code, 1)
        self.assertEqual(len(json.loads(out)["changed_failures"]), 1)

    def test_coordinates_inside_assertion_remain_changed(self):
        baseline = valid_summary(
            tests=[test_entry("alpha", "failed", "(1, 2, 3) at (4, 5, 6)")], exit_code=1
        )
        actual = valid_summary(
            tests=[test_entry("alpha", "failed", "(1, 2, 3) at (7, 8, 9)")], exit_code=1
        )
        code, out = self._run_compare(actual, baseline)
        self.assertEqual(code, 1)
        self.assertEqual(len(json.loads(out)["changed_failures"]), 1)

    def test_fixed_failure_is_ok(self):
        baseline = valid_summary(tests=[test_entry("alpha", "failed", "boom")], exit_code=1)
        actual = valid_summary(tests=[test_entry("alpha", "passed")], exit_code=0)
        code, _ = self._run_compare(actual, baseline)
        self.assertEqual(code, 0)

    def test_added_passing_ok(self):
        baseline = valid_summary(tests=[test_entry("alpha", "passed")], exit_code=0)
        actual = valid_summary(tests=[test_entry("alpha", "passed"), test_entry("beta", "passed")], exit_code=0)
        code, _ = self._run_compare(actual, baseline)
        self.assertEqual(code, 0)

    def test_optional_failure_not_treated_as_fixed(self):
        baseline = valid_summary(
            tests=[test_entry("alpha", "failed", "boom", required=False)], exit_code=0
        )
        actual = valid_summary(
            tests=[test_entry("alpha", "failed", "boom", required=True)], exit_code=1
        )
        code, out = self._run_compare(actual, baseline)
        payload = json.loads(out)
        self.assertEqual(code, 1)
        self.assertEqual(payload["fixed_failures"], [])
        self.assertTrue(payload["required_changes"])

    def test_truncated_actual_rejected_as_incomplete(self):
        baseline = valid_summary()
        actual = valid_summary(status="invalid", errors=["missing marker"])
        code, _ = self._run_compare(actual, baseline)
        self.assertEqual(code, 2)

    def test_corrupt_provenance_status_rejected(self):
        baseline = valid_summary()
        actual = valid_summary(status="bogus")
        code, _ = self._run_compare(actual, baseline)
        self.assertEqual(code, 2)


@unittest.skipUnless(
    os.name == "posix",
    "RunnerTests drives a shebang gradlew script, which needs a POSIX shell",
)
class RunnerTests(unittest.TestCase):
    """Runner verdict behavior via fake gradlew launchers (no Gradle invocation)."""

    def _fake_gradlew(self, root: str, exit_code: int, body: str = "", sleep: float = 0.0) -> None:
        repo = os.path.join(root, "repo")
        os.makedirs(repo, exist_ok=True)
        script = os.path.join(repo, "gradlew")
        body_block = textwrap.indent(textwrap.dedent(body), "    ") if body.strip() else "    pass\n"
        write(
            script,
            "#!/usr/bin/env python3\n"
            "import sys, os, time, signal\n"
            "import xml.etree.ElementTree as ET\n"
            "PREFIX = '[01:00:00] [Server thread/INFO] [minecraft/GameTestServer]: '\n"
            f"time.sleep({sleep})\n"
            "report = None\n"
            "for arg in sys.argv[1:]:\n"
            "    if arg.startswith('-Pgt6GameTestReportDir='):\n"
            "        report = arg.split('=', 1)[1]\n"
            "if report is not None:\n"
            + body_block +
            "    _dp = os.path.join(report, 'discovered.tsv')\n"
            "    _rp = os.path.join(report, 'results.xml')\n"
            "    if os.path.isfile(_dp) and os.path.isfile(_rp):\n"
            "        try:\n"
            "            _root = ET.parse(_rp).getroot()\n"
            "            _cases = list(_root.iter('testcase'))\n"
            "            _total = len(_cases)\n"
            "            _failed = sum(\n"
            "                1\n"
            "                for _tc in _cases\n"
            "                if any(_ch.tag == 'failure' for _ch in _tc)\n"
            "            )\n"
            "        except Exception:\n"
            "            _total = None\n"
            "        if _total is not None:\n"
            "            print(PREFIX + f'========= {_total} GAME TESTS COMPLETE IN 1.000s ======================')\n"
            "            if _failed:\n"
            "                print(PREFIX + f'{_failed} required tests failed :(')\n"
            "            else:\n"
            "                print(PREFIX + f'All {_total} required tests passed :)')\n"
            "            print(PREFIX + '0 optional tests failed')  # noqa: E501\n"
            "            print(PREFIX + '============================================================')\n"
            f"sys.exit({exit_code})\n",
        )
        os.chmod(script, os.stat(script).st_mode | stat.S_IEXEC)

    def _signal_gradlew(self, root: str) -> None:
        repo = os.path.join(root, "repo")
        os.makedirs(repo, exist_ok=True)
        script = os.path.join(repo, "gradlew")
        write(
            script,
            "#!/usr/bin/env python3\n"
            "import os, signal\n"
            "os.kill(os.getpid(), signal.SIGKILL)\n",
        )
        os.chmod(script, os.stat(script).st_mode | stat.S_IEXEC)

    def _run(self, root: str, timeout: int = 30):
        repo = os.path.join(root, "repo")
        report = os.path.join(root, "report")
        buf = io.StringIO()
        with redirect_stdout(buf), redirect_stderr(io.StringIO()):
            code = gate.main([
                "run",
                "--repo-root", repo,
                "--report-dir", report,
                "--timeout", str(timeout),
            ])
        summary_path = os.path.join(report, gate.SUMMARY_FILE)
        with open(summary_path, "r", encoding="utf-8") as handle:
            summary = json.load(handle)
        return code, summary

    def test_nonzero_preserved(self):
        with tempfile.TemporaryDirectory() as tmp:
            self._fake_gradlew(tmp, exit_code=1)
            code, summary = self._run(tmp)
            self.assertEqual(code, 2)  # missing evidence -> invalid
            self.assertEqual(summary["exit_code"], 1)
            self.assertFalse(summary["timed_out"])

    def test_complete_red_report(self):
        with tempfile.TemporaryDirectory() as tmp:
            self._fake_gradlew(
                tmp,
                exit_code=1,
                body='open(os.path.join(report, "discovered.tsv"), "w").write("alpha\\t1\\n")\n'
                'open(os.path.join(report, "results.xml"), "w").write('
                '\'<?xml version="1.0"?><testsuite><testcase name="alpha"><failure message="boom"/></testcase></testsuite>\')\n'
                'open(os.path.join(report, "COMPLETE"), "w").write("ok\\n")\n',
            )
            code, summary = self._run(tmp)
            self.assertEqual(code, 1)
            self.assertEqual(summary["status"], "complete")

    def test_required_failure_with_exit_zero_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            self._fake_gradlew(
                tmp,
                exit_code=0,
                body='open(os.path.join(report, "discovered.tsv"), "w").write("alpha\\t1\\n")\n'
                'open(os.path.join(report, "results.xml"), "w").write('
                '\'<?xml version="1.0"?><testsuite><testcase name="alpha"><failure message="boom"/></testcase></testsuite>\')\n'
                'open(os.path.join(report, "COMPLETE"), "w").write("ok\\n")\n',
            )
            code, summary = self._run(tmp)
            self.assertEqual(code, 2)
            self.assertEqual(summary["status"], "invalid")

    def test_all_green_with_exit_one_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            self._fake_gradlew(
                tmp,
                exit_code=1,
                body='open(os.path.join(report, "discovered.tsv"), "w").write("alpha\\t1\\n")\n'
                'open(os.path.join(report, "results.xml"), "w").write('
                '\'<?xml version="1.0"?><testsuite><testcase name="alpha"/></testsuite>\')\n'
                'open(os.path.join(report, "COMPLETE"), "w").write("ok\\n")\n',
            )
            code, summary = self._run(tmp)
            self.assertEqual(code, 2)
            self.assertEqual(summary["status"], "invalid")

    def test_signal_exit_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            self._signal_gradlew(tmp)
            code, summary = self._run(tmp)
            self.assertEqual(code, 2)
            self.assertEqual(summary["exit_code"], -9)

    def test_timeout_kills_and_marks_timed_out(self):
        with tempfile.TemporaryDirectory() as tmp:
            self._fake_gradlew(tmp, exit_code=0, sleep=30.0)
            code, summary = self._run(tmp, timeout=1)
            self.assertEqual(code, 2)
            self.assertTrue(summary["timed_out"])

    def test_optional_failure_keeps_zero_exit(self):
        with tempfile.TemporaryDirectory() as tmp:
            self._fake_gradlew(
                tmp,
                exit_code=0,
                body='open(os.path.join(report, "discovered.tsv"), "w").write("alpha\\t0\\n")\n'
                'open(os.path.join(report, "results.xml"), "w").write('
                '\'<?xml version="1.0"?><testsuite><testcase name="alpha"><skipped message="opt"/></testcase></testsuite>\')\n'
                'open(os.path.join(report, "COMPLETE"), "w").write("ok\\n")\n',
            )
            code, summary = self._run(tmp)
            self.assertEqual(code, 0)
            self.assertEqual(summary["status"], "complete")
            self.assertEqual(summary["tests"][0]["status"], "failed")
            self.assertFalse(summary["tests"][0]["required"])

    def test_launch_failure_invalid_not_traceback(self):
        with tempfile.TemporaryDirectory() as tmp:
            repo = os.path.join(tmp, "repo")
            os.makedirs(repo, exist_ok=True)  # no gradlew here
            report = os.path.join(tmp, "report")
            buf = io.StringIO()
            with redirect_stdout(buf), redirect_stderr(io.StringIO()):
                code = gate.main([
                    "run",
                    "--repo-root", repo,
                    "--report-dir", report,
                    "--timeout", "5",
                ])
            self.assertEqual(code, 2)
            with open(os.path.join(report, gate.SUMMARY_FILE), "r", encoding="utf-8") as handle:
                summary = json.load(handle)
            self.assertEqual(summary["status"], "invalid")
            self.assertTrue(summary["errors"])


class BaselineTsvTests(unittest.TestCase):
    """Guards the historical known-red baseline TSV (metadata + observation rows)."""

    def test_baseline_tsv_contents_and_shape(self):
        path = os.path.join(
            os.path.dirname(QA_DIR),
            "docs",
            "reports",
            "data",
            "P12-GAMETEST-KNOWN-RED-BASELINE.tsv",
        )
        header = "gametest_name\tlast_observed_commit\tlast_observed_date\tcluster\tassertion_message\tclassification"
        with open(path, "r", encoding="utf-8") as handle:
            lines = handle.read().splitlines()

        self.assertIn(header, lines)
        header_index = lines.index(header)

        metadata = {}
        for line in lines[:header_index]:
            key, _, value = line.partition("\t")
            metadata[key] = value

        rows = [line for line in lines[header_index + 1:] if line]
        parsed = [line.split("\t") for line in rows]

        self.assertEqual(metadata.get("schema_version"), "2")
        self.assertEqual(metadata.get("baseline_commit"), "ab42e45d2")
        self.assertEqual(metadata.get("baseline_date"), "2026-09-29")
        self.assertEqual(metadata.get("confirmation_commit"), "af7a98b705")
        self.assertEqual(metadata.get("total_tests"), "456")
        self.assertEqual(metadata.get("red_count"), "14")
        self.assertEqual(metadata.get("summary_line"), "14 required tests failed :(")
        self.assertEqual(metadata.get("red_count"), str(len(rows)))
        self.assertEqual(len(rows), 14)

        # The baseline is history, not a mutable list: pin every row exactly, so replacing
        # or editing any known-red entry fails here instead of silently redefining the baseline.
        self.assertEqual([tuple(row) for row in parsed], [
            ("everycatalogcarriercanbeminedwithoutlossorduplication", "af7a98b705", "2026-09-29", "stale-expectation", "Expected one D092/self-drop carrier for gt6modern:deepslate_small_almandine_ore, count=2", "test-stale-expectation"),
            ("frontreceiverconsumesandroofneighbourimmediatelyblocksthenrestores", "af7a98b705", "2026-09-29", "solar-eu-delta-mismatch", "front receiver did not receive solar EU: expected delta 16, got 2", "product-defect-candidate"),
            ("heldcontainersrespectstackinventoryfullandcreativetransactions", "af7a98b705", "2026-09-29", "fluid-fixture-0-1000", "could not prepare fluid fixture: 0/1000", "harness-environment"),
            ("naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce", "af7a98b705", "2026-09-29", "requires-normal-terrain", "Natural layer lifecycle requires normal terrain, not flat fixtures", "test-design-unsatisfiable"),
            ("naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce", "af7a98b705", "2026-09-29", "requires-normal-terrain", "Natural ore lifecycle requires normal terrain, not flat fixtures", "test-design-unsatisfiable"),
            ("normalterrainsuppliesrealtreeleavesandhandcollectiblesticks", "af7a98b705", "2026-09-29", "requires-normal-terrain", "natural gate requires normal terrain", "test-design-unsatisfiable"),
            ("primaryslabmergerequiresmatchingfamilyandcolor", "af7a98b705", "2026-09-29", "wrong-block-property", "Cannot set property IntegerProperty{name=color, values=[0-15]} as it does not exist in Block{gt6modern:cfoam}", "test-code-bug"),
            ("realplacementfaceshostfillsgasandexposesnocapability", "af7a98b705", "2026-09-29", "fluid-fixture-0-1000", "could not prepare fluid fixture: 0/1000", "harness-environment"),
            ("realrandomtickhonorslightandoneinsevengate", "af7a98b705", "2026-09-29", "probabilistic-dark-setup", "dark random-tick setup has light 14", "flaky-probabilistic"),
            ("registeredfiltersacceptgasandplasmaandvoidbeforefiltering", "af7a98b705", "2026-09-29", "fluid-fixture-0-1000", "could not prepare fluid fixture: 0/1000", "harness-environment"),
            ("registeredfiltersrejectgasandacidacceptmagicandvoidbeforefiltering", "af7a98b705", "2026-09-29", "fluid-fixture-0-1000", "could not prepare fluid fixture: 0/1000", "harness-environment"),
            ("registeredphaseandacidfiltersrunbeforehostmutation", "af7a98b705", "2026-09-29", "acid-funnel-not-consuming", "acid-proof funnel did not consume the acid container: 1 gt6modern:sulfuric_acid_bucket", "product-defect-candidate"),
            ("saplingandlogcallbacksreachtheiractualmachineindexes", "af7a98b705", "2026-09-29", "nosuchelement-no-stack", "java.util.NoSuchElementException", "needs-stacktrace"),
            ("verifytreeproductsafteractualserverrestart", "af7a98b705", "2026-09-29", "same-jvm-restart-refusal", "restart verification refuses same-JVM prepare/verify; stop and restart required", "test-design-unsatisfiable"),
        ])

        for fields in parsed:
            self.assertEqual(len(fields), 6, fields)

        names = [fields[0] for fields in parsed]
        self.assertEqual(names, sorted(names))
        self.assertEqual(len(set(names)), len(names))

        for fields in parsed:
            self.assertNotEqual(fields[5], "ambiguous-runtime-class", fields)


if __name__ == "__main__":
    unittest.main()
