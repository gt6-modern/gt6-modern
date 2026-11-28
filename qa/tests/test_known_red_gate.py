#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
"""Tests for the known-red attribution gate (#389).

The comparison logic in `compare_summaries` answers "did this run change?" against a full prior
summary. That is not the same question as "is every red we currently have one we have agreed to
live with?", which is what stops a known-red list from becoming a rubber stamp. These cases pin
that second question in both directions.
"""

from __future__ import annotations

import json
import shutil
import os
import sys
import uuid
import unittest
from contextlib import redirect_stderr, redirect_stdout
from io import StringIO

HERE = os.path.dirname(os.path.abspath(__file__))
QA_DIR = os.path.dirname(HERE)
if QA_DIR not in sys.path:
    sys.path.insert(0, QA_DIR)

import gametest_gate as gate  # noqa: E402

# tempfile creates its directories with mode 0o700, which some sandboxes refuse to write into (and
# refuse to chmod wider). Fixtures are therefore made with a plain makedirs under `.tmp-test/`,
# which is gitignored; nothing under test depends on where they live.
FIXTURE_ROOT = os.path.join(os.path.dirname(QA_DIR), ".tmp-test")
os.makedirs(FIXTURE_ROOT, exist_ok=True)


def summary(
    statuses: dict[str, str],
    messages: dict[str, str] | None = None,
    optional: set[str] | None = None,
) -> dict:
    """A complete summary carrying the provenance fields the gate validates."""
    total = len(statuses)
    optional_ids = optional or set()
    # The console line says "required tests failed", and the gate cross-checks it against the
    # derived required-only count, so an optional failure must not inflate it.
    failed = sum(
        1
        for tid, status in statuses.items()
        if status == "failed" and tid not in optional_ids
    )
    console = f"{total} GAME TESTS COMPLETE IN 1s\n" + (
        f"{failed} required tests failed :(\n" if failed else f"All {total} required tests passed :)\n"
    )
    return {
        "schema_version": gate.SCHEMA_VERSION,
        "kind": "gametest-summary",
        "captured_at": "2026-10-31T00:00:00Z",
        "git_revision": "unavailable",
        "report_dir": "fixture",
        "command": ["fixture"],
        "timed_out": False,
        "exit_code": 1 if failed else 0,  # required failures decide the exit code
        "duration_seconds": 1.0,
        "status": "complete",
        "errors": [],
        "console": console,
        "tests": [
            {
                "id": test_id,
                "status": status,
                "required": test_id not in (optional or set()),
                "message": "" if status == "passed" else (messages or {}).get(test_id, "boom"),
            }
            for test_id, status in statuses.items()
        ],
    }


def ledger(entries: list[dict]) -> dict:
    return {"schemaVersion": 1, "entries": entries}


def entry(
    test_id: str, attribution: str = "product-bug", note: str = "why", message: str = "boom"
) -> dict:
    return {"testId": test_id, "attribution": attribution, "note": note, "message": message}


class KnownRedCheckTest(unittest.TestCase):
    def test_every_red_attributed_is_ok(self) -> None:
        result = gate.check_known_red(
            summary({"a": "failed", "b": "passed"}),
            ledger([entry("a")]),
        )
        self.assertTrue(result["ok"])
        self.assertEqual(["a"], [item["id"] for item in result["attributed"]])
        self.assertEqual([], result["new_red"])
        self.assertEqual([], result["stale_entries"])

    def test_a_red_missing_from_the_ledger_fails(self) -> None:
        result = gate.check_known_red(
            summary({"a": "failed", "b": "failed"}),
            ledger([entry("a")]),
        )
        self.assertFalse(result["ok"])
        self.assertEqual(["b"], result["new_red"],
                         "an unattributed failure is what this gate exists to catch")

    def test_a_ledger_entry_that_stopped_failing_is_stale(self) -> None:
        result = gate.check_known_red(
            summary({"a": "passed"}),
            ledger([entry("a")]),
        )
        self.assertFalse(result["ok"])
        self.assertEqual(["a"], result["stale_entries"],
                         "a baseline nobody prunes starts hiding fixes")

    def test_an_entry_for_a_test_that_no_longer_exists_is_stale(self) -> None:
        result = gate.check_known_red(summary({"b": "passed"}), ledger([entry("gone")]))
        self.assertEqual(["gone"], result["stale_entries"])

    def test_a_known_red_that_now_fails_differently_is_not_attributed(self) -> None:
        result = gate.check_known_red(
            summary({"a": "failed"}, {"a": "the machine exploded"}),
            ledger([entry("a", message="missing sapling fixture")]),
        )
        self.assertFalse(result["ok"], "a changed failure is a new defect, not the old one")
        self.assertEqual([], result["attributed"])
        self.assertEqual([], result["new_red"], "the id is known; the message is not")
        self.assertEqual(1, len(result["drifted"]))
        self.assertEqual("missing sapling fixture", result["drifted"][0]["expected_message"])
        self.assertEqual("the machine exploded", result["drifted"][0]["actual_message"])

    def test_the_native_position_prefix_does_not_count_as_drift(self) -> None:
        result = gate.check_known_red(
            summary({"a": "failed"}, {"a": "(1, 2, 3) expected <x> but was <y>"}),
            ledger([entry("a", message="expected <x> but was <y>")]),
        )
        self.assertTrue(result["ok"], "only the leading native position is ignored")

    def test_an_empty_ledger_passes_a_clean_run(self) -> None:
        result = gate.check_known_red(summary({"a": "passed"}), ledger([]))
        self.assertTrue(result["ok"])

    def test_an_optional_skip_is_not_counted_as_red(self) -> None:
        # "skipped" is not a status a summary may carry (VALID_STATUSES); the parser records a
        # native skipped OPTIONAL test as status="failed", required=false. That shape must not
        # demand a ledger entry - the gate's own exit code ignores optional failures too.
        result = gate.check_known_red(
            summary({"a": "failed"}, optional={"a"}), ledger([])
        )
        self.assertTrue(result["ok"], "an optional failure is not a red the ledger must cover")
        self.assertEqual([], result["new_red"])

    def test_a_required_failure_is_still_a_red(self) -> None:
        result = gate.check_known_red(summary({"a": "failed"}), ledger([]))
        self.assertFalse(result["ok"])
        self.assertEqual(["a"], result["new_red"])

    def test_an_entry_whose_test_now_only_skips_is_stale(self) -> None:
        result = gate.check_known_red(
            summary({"a": "failed"}, optional={"a"}), ledger([entry("a")])
        )
        self.assertEqual(["a"], result["stale_entries"])
        self.assertFalse(result["ok"], "the ledger still claims a red that no longer gates")


class KnownRedLedgerValidationTest(unittest.TestCase):
    def write(self, payload) -> str:
        path = os.path.join(FIXTURE_ROOT, f"known-red-{uuid.uuid4().hex}.json")
        with open(path, "w", encoding="utf-8") as handle:
            json.dump(payload, handle)
        self.addCleanup(os.unlink, path)
        return path

    def test_accepts_a_well_formed_entry(self) -> None:
        path = self.write(ledger([entry("a", "environment", "fixture needs a display")]))
        loaded = gate.load_known_red(path)
        self.assertEqual("environment", loaded["entries"][0]["attribution"])

    def test_rejects_an_unknown_attribution(self) -> None:
        path = self.write(ledger([entry("a", "because", "no reason given")]))
        with self.assertRaises(ValueError) as raised:
            gate.load_known_red(path)
        self.assertIn("attribution must be one of", str(raised.exception))

    def test_rejects_a_missing_note(self) -> None:
        path = self.write(ledger([{"testId": "a", "attribution": "product-bug"}]))
        with self.assertRaises(ValueError) as raised:
            gate.load_known_red(path)
        self.assertIn("note", str(raised.exception))

    def test_rejects_a_missing_message(self) -> None:
        path = self.write(ledger([{"testId": "a", "attribution": "product-bug", "note": "why"}]))
        with self.assertRaises(ValueError) as raised:
            gate.load_known_red(path)
        self.assertIn("message", str(raised.exception))

    def test_rejects_a_blank_test_id(self) -> None:
        path = self.write(ledger([entry("   ")]))
        with self.assertRaises(ValueError) as raised:
            gate.load_known_red(path)
        self.assertIn("testId", str(raised.exception))

    def test_rejects_a_duplicate_entry(self) -> None:
        path = self.write(ledger([entry("a"), entry("a")]))
        with self.assertRaises(ValueError) as raised:
            gate.load_known_red(path)
        self.assertIn("duplicate", str(raised.exception))


class KnownRedCommandTest(unittest.TestCase):
    def run_cli(self, actual: dict, entries: list[dict]) -> tuple[int, str]:
        tmp = os.path.join(FIXTURE_ROOT, uuid.uuid4().hex)
        os.makedirs(tmp)
        try:
            actual_path = os.path.join(tmp, "actual.json")
            ledger_path = os.path.join(tmp, "known.json")
            with open(actual_path, "w", encoding="utf-8") as handle:
                json.dump(actual, handle)
            with open(ledger_path, "w", encoding="utf-8") as handle:
                json.dump(ledger(entries), handle)
            buffer = StringIO()
            with redirect_stdout(buffer), redirect_stderr(StringIO()):
                code = gate.main(["known-red", "--actual", actual_path, "--file", ledger_path])
            return code, buffer.getvalue()
        finally:
            shutil.rmtree(tmp, ignore_errors=True)

    def test_exit_zero_when_the_only_failure_is_optional(self) -> None:
        # End to end through main(): load_summary -> validate_summary -> check_known_red, with
        # the shape the parser really produces for a native skipped optional test.
        code, output = self.run_cli(summary({"a": "failed"}, optional={"a"}), [])
        self.assertEqual(0, code, output)

    def test_exit_zero_when_every_red_is_attributed(self) -> None:
        code, output = self.run_cli(summary({"a": "failed"}), [entry("a")])
        self.assertEqual(0, code)
        self.assertIn('"ok": true', output)

    def test_exit_one_on_a_new_red(self) -> None:
        code, output = self.run_cli(summary({"a": "failed"}), [])
        self.assertEqual(1, code)
        self.assertIn('"new_red"', output)

    def test_exit_two_on_a_malformed_ledger(self) -> None:
        code, _ = self.run_cli(summary({"a": "failed"}), [entry("a", "made-up")])
        self.assertEqual(2, code)


if __name__ == "__main__":
    unittest.main()
