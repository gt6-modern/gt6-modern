#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
"""On-demand GameTest capture/compare gate (manual only; no CI/workflow changes).

The `run` command launches the existing Gradle GameTest run with a fresh native
report directory and records a validated summary.json. The `compare` command
compares a current complete actual run against a prior complete actual run by
exact test ID and error message. There is no `run --baseline`; capture and
compare are deliberately separate so prior evidence stays immutable.

This tool never accepts EULA/legal terms and never edits CI workflows.
"""

from __future__ import annotations

import argparse
import datetime
import json
import math
import os
import re
import signal
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET

SCHEMA_VERSION = 1
DEFAULT_TIMEOUT = 1800
COMPLETE_MARKER = "COMPLETE"
DISCOVERED_FILE = "discovered.tsv"
RESULTS_FILE = "results.xml"
CONSOLE_FILE = "console.log"
SUMMARY_FILE = "summary.json"
KNOWN_RED_FILE = "gametest-known-red.json"

# A red is only tolerable when someone has said which kind it is. The vocabulary is closed on
# purpose: "product-bug" is a real defect we have not fixed yet, "stale-expectation" is a test that
# still describes legacy behaviour, "environment" is a fixture that cannot run here.
KNOWN_RED_ATTRIBUTIONS = frozenset({"product-bug", "stale-expectation", "environment"})

VALID_STATUSES = ("passed", "failed")
_TRUE_FLAGS = ("1", "true")
_FALSE_FLAGS = ("0", "false")
_ISO_UTC_RE = re.compile(r"^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}Z$")


# --------------------------------------------------------------------------- #
# Small helpers
# --------------------------------------------------------------------------- #

def log(message: str) -> None:
    print(message, file=sys.stderr)


def _now_iso() -> str:
    return datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def _git_revision(repo_root: str) -> str:
    """Best-effort git revision; explicit 'unavailable' on any problem."""
    try:
        out = subprocess.run(
            ["git", "-C", repo_root, "rev-parse", "HEAD"],
            capture_output=True,
            text=True,
            timeout=20,
        )
        if out.returncode == 0 and out.stdout.strip():
            return out.stdout.strip()
    except Exception:
        pass
    return "unavailable"


def _read_text(path: str) -> str:
    with open(path, "r", encoding="utf-8", errors="replace") as handle:
        return handle.read()


# --------------------------------------------------------------------------- #
# Parsing native artifacts
# --------------------------------------------------------------------------- #

def parse_discovered(path: str) -> list[tuple[str, bool]]:
    """Return sorted unique (test_id, required) from discovered.tsv.

    Exactly two tab-separated columns are required. The required flag must be a
    recognized literal; unrecognized text is a hard error, never silently False.
    """
    rows: list[tuple[str, bool]] = []
    seen: set[str] = set()
    text = _read_text(path)
    for raw in text.splitlines():
        line = raw.strip()
        if not line:
            continue
        parts = line.split("\t")
        if len(parts) != 2:
            raise ValueError(f"malformed discovered row (need 2 columns): {line!r}")
        test_id = parts[0].strip()
        flag = parts[1].strip().lower()
        if not test_id or any(ch.isspace() for ch in test_id):
            raise ValueError(f"blank/whitespace test id in discovered.tsv: {line!r}")
        if flag in _TRUE_FLAGS:
            required = True
        elif flag in _FALSE_FLAGS:
            required = False
        else:
            raise ValueError(f"malformed required flag in discovered.tsv: {line!r}")
        if test_id in seen:
            raise ValueError(f"duplicate test id in discovered.tsv: {test_id}")
        seen.add(test_id)
        rows.append((test_id, required))
    if not rows:
        raise ValueError("discovered.tsv is empty")
    rows.sort(key=lambda item: item[0])
    return rows


def parse_results(path: str) -> list[dict]:
    """Parse the native JUnit-like XML into per-testcase records.

    Supports a bare <testsuite> root or a <testsuites> wrapper. A testcase must
    carry exactly one recognized terminal child (failure/error/skipped) or none
    (passed). Conflicting/duplicate terminal tags are rejected, as is an empty
    result set. The native `skipped` tag represents an OPTIONAL failure, so it is
    recorded as failed-with-optional and never as passed.
    """
    with open(path, "rb") as handle:
        data = handle.read()
    if not data.strip():
        raise ValueError("results.xml is empty/truncated")
    try:
        root = ET.fromstring(data)
    except ET.ParseError as exc:
        raise ValueError(f"results.xml is not valid XML: {exc}") from exc

    if root.tag not in ("testsuite", "testsuites"):
        raise ValueError(f"unexpected results.xml root element: {root.tag!r}")

    records: list[dict] = []
    seen: set[str] = set()
    for testcase in root.iter("testcase"):
        name = testcase.get("name")
        if not name or not name.strip():
            raise ValueError("results.xml testcase without name")
        if name in seen:
            raise ValueError(f"duplicate testcase name in results.xml: {name}")
        seen.add(name)

        terminal = [child for child in testcase if child.tag in ("failure", "error", "skipped")]
        if len(terminal) > 1:
            raise ValueError(f"results.xml testcase has conflicting terminal tags: {name}")
        if not terminal:
            records.append({"id": name, "observed": "passed", "message": ""})
            continue

        node = terminal[0]
        if node.tag == "skipped":
            # Vanilla: skipped == optional failure, never a pass.
            message = node.get("message") or (node.text or "")
            records.append({"id": name, "observed": "skipped", "message": message.strip()})
        else:
            message = node.get("message") or (node.text or "")
            records.append({"id": name, "observed": "failed", "message": message.strip()})

    if not records:
        raise ValueError("results.xml contains no testcase elements")
    return records


# --------------------------------------------------------------------------- #
# Validation
# --------------------------------------------------------------------------- #

def validate_run(report_dir: str) -> dict:
    """Validate a raw report directory. Returns a validated summary dict.

    Raises ValueError when the evidence is incomplete or inconsistent.
    """
    errors: list[str] = []
    marker = os.path.join(report_dir, COMPLETE_MARKER)
    discovered_path = os.path.join(report_dir, DISCOVERED_FILE)
    results_path = os.path.join(report_dir, RESULTS_FILE)

    if not os.path.isfile(marker):
        errors.append("missing completion marker (native reporter finish() not confirmed)")
    if not os.path.isfile(discovered_path):
        errors.append("missing discovered.tsv (startup manifest)")
    if not os.path.isfile(results_path):
        errors.append("missing native results.xml")

    discovered: list[tuple[str, bool]] = []
    records: list[dict] = []
    if os.path.isfile(discovered_path):
        try:
            discovered = parse_discovered(discovered_path)
        except ValueError as exc:
            errors.append(str(exc))
    if os.path.isfile(results_path):
        try:
            records = parse_results(results_path)
        except ValueError as exc:
            errors.append(str(exc))

    discovered_ids = {tid for tid, _ in discovered}
    result_ids = {rec["id"] for rec in records}
    missing = sorted(discovered_ids - result_ids)
    extra = sorted(result_ids - discovered_ids)
    if missing:
        errors.append("registered tests with no result: " + ", ".join(missing))
    if extra:
        errors.append("results without a registered test: " + ", ".join(extra))

    required_by_id = {tid: req for tid, req in discovered}
    tests = []
    for rec in records:
        required = required_by_id.get(rec["id"])
        observed = rec["observed"]
        if observed == "passed":
            status = "passed"
        else:
            # failed and skipped both carry an assertion message; skipped means
            # the test was optional, so status is failed with required=false.
            status = "failed"
        if observed == "skipped" and required:
            # A required test cannot be reported as skipped by the native reporter.
            errors.append(f"skipped result for a required test: {rec['id']}")
        tests.append(
            {
                "id": rec["id"],
                "required": bool(required) if required is not None else True,
                "status": status,
                "message": rec["message"],
            }
        )
    tests.sort(key=lambda item: item["id"])

    required_failures = [t for t in tests if t["status"] == "failed" and t["required"]]
    return {
        "errors": errors,
        "tests": tests,
        "required_failures": required_failures,
        "complete": not errors,
    }


def expected_exit_code(tests: list[dict]) -> int:
    """Gradle exits 0 for all-passed, 1 when required failures exist."""
    required_failures = [t for t in tests if t.get("status") == "failed" and t.get("required")]
    return 1 if required_failures else 0


_COMPLETE_LINE_RE = re.compile(r"(\d+)\s+GAME TESTS COMPLETE IN ")
_REQUIRED_FAILED_RE = re.compile(r"(\d+) required tests failed :\(")
_REQUIRED_PASSED_RE = re.compile(r"All (\d+) required tests passed :\)")
_CRASH_RE = re.compile(r"Game test server crashed")


def _console_evidence_errors(summary: dict, label: str) -> list[str]:
    """Verify the captured console has exactly one native completion summary
    whose counts match the recorded tests and required manifest."""
    errors: list[str] = []
    console = summary.get("console")
    if not isinstance(console, str):
        return [f"{label}: console is not a string"]
    if _CRASH_RE.search(console):
        errors.append(f"{label}: console shows 'Game test server crashed'")

    lines = console.splitlines()
    complete_lines = [line for line in lines if _COMPLETE_LINE_RE.search(line)]
    if len(complete_lines) != 1:
        errors.append(
            f"{label}: expected exactly one native GAME TESTS COMPLETE line, found {len(complete_lines)}"
        )
        return errors

    line = complete_lines[0]
    total_match = _COMPLETE_LINE_RE.search(line)
    if not total_match:
        errors.append(f"{label}: cannot parse native test total from line: {line!r}")
        return errors
    native_total = int(total_match.group(1))

    tests = summary.get("tests", [])
    if not isinstance(tests, list):
        errors.append(f"{label}: tests is not a list")
        return errors
    if native_total != len(tests):
        errors.append(
            f"{label}: native total {native_total} does not match recorded test count {len(tests)}"
        )

    required_count = sum(1 for t in tests if isinstance(t, dict) and t.get("required"))
    required_failures = sum(
        1
        for t in tests
        if isinstance(t, dict) and t.get("status") == "failed" and t.get("required")
    )

    idx = lines.index(line)
    tail = lines[idx + 1 :]
    failed_line = next((l for l in tail if _REQUIRED_FAILED_RE.search(l)), None)
    passed_line = next((l for l in tail if _REQUIRED_PASSED_RE.search(l)), None)
    if failed_line is not None:
        reported = int(_REQUIRED_FAILED_RE.search(failed_line).group(1))
        if reported != required_failures:
            errors.append(
                f"{label}: console required-failure count {reported} does not match derived {required_failures}"
            )
        if passed_line is not None:
            errors.append(f"{label}: console has both failed and passed required summary lines")
    elif passed_line is not None:
        reported = int(_REQUIRED_PASSED_RE.search(passed_line).group(1))
        if required_failures != 0:
            errors.append(
                f"{label}: console reports all {reported} required passed but derived {required_failures} failed"
            )
        # Minecraft 1.21.1 GameTestServer logs getTotalCount() on this line
        # despite the "required" wording, so it must equal the native total.
        if reported != native_total:
            errors.append(
                f"{label}: console required-pass count {reported} does not match native total {native_total}"
            )
    else:
        errors.append(f"{label}: console has no native required-test summary line")
    return errors


def _status_invariant_errors(summary: dict, label: str) -> list[str]:
    """Re-derive status/exit invariants from the recorded test list."""
    errors: list[str] = []
    status = summary.get("status")
    exit_code = summary.get("exit_code")
    if summary.get("timed_out"):
        errors.append(f"{label}: run timed out")
    if isinstance(exit_code, int) and not isinstance(exit_code, bool):
        if exit_code not in (0, 1):
            errors.append(f"{label}: nonstandard process status {exit_code} (signal/infra)")
    else:
        errors.append(f"{label}: exit_code is not an integer")
    if status == "complete":
        if errors:
            return errors
        tests = summary.get("tests", [])
        expected = expected_exit_code(tests)
        if exit_code != expected:
            errors.append(
                f"{label}: complete run exit {exit_code} does not match derived exit {expected}"
            )
        errors.extend(_console_evidence_errors(summary, label))
    return errors


# --------------------------------------------------------------------------- #
# run command
# --------------------------------------------------------------------------- #

def _capture_subprocess(command: list[str], timeout: int, cwd: str | None) -> dict:
    """Run command in its own process group; kill the group on timeout.

    Returns a dict with console/exit_code/timed_out/duration_seconds. A launcher
    start failure (OSError) is surfaced through launch_error instead of raising.
    """
    result = {
        "console": "",
        "exit_code": None,
        "timed_out": False,
        "duration_seconds": 0.0,
        "launch_error": None,
    }
    started = time.time()
    try:
        proc = subprocess.Popen(
            command,
            cwd=cwd,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            start_new_session=True,
        )
    except OSError as exc:
        result["launch_error"] = f"could not launch {command[0]!r}: {exc}"
        result["duration_seconds"] = round(time.time() - started, 3)
        return result

    timed_out = False
    try:
        out, _ = proc.communicate(timeout=timeout)
    except subprocess.TimeoutExpired:
        timed_out = True
        try:
            os.killpg(os.getpgid(proc.pid), signal.SIGKILL)
        except OSError:
            proc.kill()
        out, _ = proc.communicate()
    result["console"] = out or ""
    result["exit_code"] = proc.returncode
    result["timed_out"] = timed_out
    result["duration_seconds"] = round(time.time() - started, 3)
    return result


def make_summary(
    report_dir: str,
    repo_root: str,
    command: list[str],
    capture: dict,
) -> dict:
    summary = {
        "schema_version": SCHEMA_VERSION,
        "kind": "gametest-summary",
        "captured_at": _now_iso(),
        "git_revision": _git_revision(repo_root),
        "report_dir": report_dir,
        "command": command,
        "exit_code": capture["exit_code"],
        "timed_out": capture["timed_out"],
        "duration_seconds": capture["duration_seconds"],
        "status": "incomplete",
        "errors": [],
        "tests": [],
        "console": capture["console"],
    }
    if capture.get("launch_error"):
        summary["status"] = "invalid"
        summary["errors"].append(capture["launch_error"])
        return summary

    if capture["timed_out"]:
        summary["errors"].append(
            f"run timed out after {capture['duration_seconds']}s (child group killed)"
        )

    try:
        validated = validate_run(report_dir)
    except Exception as exc:  # pragma: no cover - defensive
        summary["errors"].append(f"validation crashed: {exc}")
        summary["status"] = "invalid"
        return summary

    summary["tests"] = validated["tests"]
    summary["errors"].extend(validated["errors"])

    if not summary["errors"]:
        summary["status"] = "complete"
    else:
        summary["status"] = "invalid"

    if summary["status"] == "complete":
        summary["errors"].extend(_status_invariant_errors(summary, "run"))
        if summary["errors"]:
            summary["status"] = "invalid"
    return summary


def cmd_run(args: argparse.Namespace) -> int:
    if args.timeout <= 0:
        log("error: --timeout must be positive")
        return 2

    report_dir = args.report_dir
    if not report_dir:
        report_dir = tempfile.mkdtemp(prefix="gametest-gate-")
    report_dir = os.path.abspath(report_dir)
    if os.path.exists(report_dir) and os.listdir(report_dir):
        log(f"refusing to reuse non-empty report dir: {report_dir}")
        return 2
    os.makedirs(report_dir, exist_ok=True)

    repo_root = args.repo_root or os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
    gradlew = os.path.join(repo_root, "gradlew")
    command = [
        gradlew,
        ":neoforge:runGameTest",
        "--no-daemon",
        "--console=plain",
        f"-Pgt6GameTestReportDir={report_dir}",
    ]
    log("launching: " + " ".join(command))
    capture = _capture_subprocess(command, args.timeout, repo_root)

    try:
        with open(os.path.join(report_dir, CONSOLE_FILE), "w", encoding="utf-8", errors="replace") as handle:
            handle.write(capture["console"])
    except OSError as exc:
        log(f"warning: could not write console log: {exc}")

    summary = make_summary(report_dir, repo_root, command, capture)
    summary_path = os.path.join(report_dir, SUMMARY_FILE)
    with open(summary_path, "w", encoding="utf-8") as handle:
        json.dump(summary, handle, indent=2, sort_keys=True)
        handle.write("\n")
    log(f"wrote {summary_path} (status={summary['status']}, exit={summary['exit_code']})")

    if summary["status"] != "complete":
        return 2
    required_failures = [t for t in summary["tests"] if t["status"] == "failed" and t["required"]]
    return 1 if required_failures else 0


# --------------------------------------------------------------------------- #
# compare command
# --------------------------------------------------------------------------- #

def load_summary(path: str) -> dict:
    with open(path, "r", encoding="utf-8") as handle:
        data = json.load(handle)
    if not isinstance(data, dict):
        raise ValueError(f"summary is not an object: {path}")
    return data


def validate_summary(summary: dict) -> None:
    """Validate full capture provenance shape and invariants."""
    if summary.get("schema_version") != SCHEMA_VERSION:
        raise ValueError(f"unsupported schema_version: {summary.get('schema_version')!r}")
    if summary.get("kind") != "gametest-summary":
        raise ValueError("summary kind is not gametest-summary")

    captured_at = summary.get("captured_at")
    if not isinstance(captured_at, str) or not _ISO_UTC_RE.match(captured_at):
        raise ValueError(f"captured_at is not an ISO-8601 UTC timestamp: {captured_at!r}")
    try:
        datetime.datetime.strptime(captured_at, "%Y-%m-%dT%H:%M:%SZ")
    except ValueError as exc:
        raise ValueError(f"captured_at is not a valid datetime: {captured_at!r}") from exc

    revision = summary.get("git_revision")
    if not isinstance(revision, str) or not revision:
        raise ValueError("git_revision must be a non-empty string (or 'unavailable')")
    if revision != "unavailable" and not re.fullmatch(r"[0-9a-f]{40}", revision):
        raise ValueError(
            "git_revision must be 'unavailable' or a 40-char lowercase hex revision: "
            f"{revision!r}"
        )

    if not isinstance(summary.get("report_dir"), str) or not summary["report_dir"]:
        raise ValueError("report_dir must be a non-empty string")

    if not isinstance(summary.get("command"), list) or not all(
        isinstance(part, str) for part in summary["command"]
    ):
        raise ValueError("command must be a list of strings")

    if not isinstance(summary.get("timed_out"), bool):
        raise ValueError("timed_out must be a boolean")

    exit_code = summary.get("exit_code")
    if exit_code is not None and (not isinstance(exit_code, int) or isinstance(exit_code, bool)):
        raise ValueError("exit_code must be an integer or null")

    duration = summary.get("duration_seconds")
    if not isinstance(duration, (int, float)) or isinstance(duration, bool) or duration < 0:
        raise ValueError("duration_seconds must be a non-negative number")
    if not math.isfinite(duration):
        raise ValueError("duration_seconds must be finite")

    status = summary.get("status")
    if status not in ("complete", "invalid", "incomplete"):
        raise ValueError(f"unknown summary status: {status!r}")
    if not isinstance(summary.get("errors"), list):
        raise ValueError("summary errors must be a list")
    if not isinstance(summary.get("tests"), list):
        raise ValueError("summary tests must be a list")
    if not summary["tests"]:
        raise ValueError("summary tests must be non-empty")

    if not isinstance(summary.get("console"), str):
        raise ValueError("summary console must be a string")

    seen: set[str] = set()
    for test in summary["tests"]:
        if not isinstance(test, dict):
            raise ValueError("test entry is not an object")
        tid = test.get("id")
        if not isinstance(tid, str) or not tid:
            raise ValueError("test entry has no id")
        if tid in seen:
            raise ValueError(f"duplicate test id: {tid}")
        seen.add(tid)
        if not isinstance(test.get("required"), bool):
            raise ValueError(f"required flag must be boolean for {tid}")
        st = test.get("status")
        if st not in VALID_STATUSES:
            raise ValueError(f"unknown status for {tid}: {st!r}")
        message = test.get("message")
        if not isinstance(message, str):
            raise ValueError(f"message must be a string for {tid}")
        if st == "passed" and message.strip():
            raise ValueError(f"passed test has an assertion message: {tid}")


def require_complete_actual(summary: dict, label: str) -> None:
    if summary.get("status") != "complete":
        raise ValueError(f"{label} is not a complete run (status={summary.get('status')!r})")
    if summary.get("errors"):
        raise ValueError(f"{label} has validation errors: {summary['errors']}")
    invariants = _status_invariant_errors(summary, label)
    if invariants:
        raise ValueError("; ".join(invariants))


_NATIVE_POSITION_RE = re.compile(r"^\(-?\d+, -?\d+, -?\d+\) ")


def normalize_message(message: str) -> str:
    """Strip only the exact native leading '(x, y, z) ' failure position prefix.

    Inner coordinates and all other content are preserved verbatim; only the
    leading native signature that shifts every run is removed for comparison.
    """
    return _NATIVE_POSITION_RE.sub("", message, count=1)


def compare_summaries(actual: dict, baseline: dict) -> dict:
    actual_by_id = {t["id"]: t for t in actual["tests"]}
    baseline_by_id = {t["id"]: t for t in baseline["tests"]}

    unexpected_failures: list[dict] = []
    fixed: list[str] = []
    changed: list[dict] = []
    added_passing: list[str] = []
    missing_failed: list[str] = []
    missing_baseline: list[str] = []
    required_changed: list[dict] = []

    actual_failed = {tid: t for tid, t in actual_by_id.items() if t["status"] == "failed"}
    baseline_failed = {tid: t for tid, t in baseline_by_id.items() if t["status"] == "failed"}

    for tid, test in actual_failed.items():
        if tid not in baseline_failed:
            unexpected_failures.append({"id": tid, "message": test.get("message", "")})

    for tid, test in baseline_failed.items():
        if tid not in actual_by_id:
            missing_failed.append(tid)
            continue
        actual_test = actual_by_id[tid]
        if actual_test["status"] == "passed":
            # Only an observed pass counts as fixed; skipped is not a fix.
            fixed.append(tid)
        elif actual_test["status"] == "failed":
            if normalize_message(actual_test.get("message", "").strip()) != normalize_message(
                test.get("message", "").strip()
            ):
                changed.append(
                    {
                        "id": tid,
                        "baseline_message": test.get("message", ""),
                        "actual_message": actual_test.get("message", ""),
                    }
                )

    for tid, actual_test in actual_by_id.items():
        baseline_test = baseline_by_id.get(tid)
        if baseline_test is not None and baseline_test.get("required") != actual_test.get("required"):
            required_changed.append(
                {
                    "id": tid,
                    "baseline_required": baseline_test.get("required"),
                    "actual_required": actual_test.get("required"),
                }
            )

    for tid, test in actual_by_id.items():
        if tid not in baseline_by_id and test["status"] == "passed":
            added_passing.append(tid)

    for tid in sorted(baseline_by_id):
        if tid not in actual_by_id:
            missing_baseline.append(tid)

    problems = bool(
        unexpected_failures or changed or missing_failed or missing_baseline or required_changed
    )
    return {
        "unexpected_failures": sorted(unexpected_failures, key=lambda t: t["id"]),
        "changed_failures": sorted(changed, key=lambda t: t["id"]),
        "required_changes": sorted(required_changed, key=lambda t: t["id"]),
        "fixed_failures": sorted(fixed),
        "missing_failed_ids": sorted(missing_failed),
        "missing_baseline_ids": sorted(missing_baseline),
        "added_passing": sorted(added_passing),
        "ok": not problems,
    }


def load_known_red(path: str) -> dict:
    """Load and validate the partial known-red ledger (#389).

    The ledger names every red the project has *decided* to live with, and says why. It is
    deliberately small: only failures go in it, not the full 1,400-test inventory, so ordinary
    test churn does not touch it.
    """
    with open(path, encoding="utf-8") as handle:
        data = json.load(handle)
    if not isinstance(data, dict):
        raise ValueError("known-red ledger must be a JSON object")
    entries = data.get("entries")
    if not isinstance(entries, list):
        raise ValueError("known-red ledger needs an 'entries' array")
    seen: set[str] = set()
    for index, entry in enumerate(entries):
        where = f"entries[{index}]"
        if not isinstance(entry, dict):
            raise ValueError(f"{where} must be an object")
        test_id = entry.get("testId")
        if not isinstance(test_id, str) or not test_id.strip():
            raise ValueError(f"{where} needs a non-empty 'testId'")
        if test_id in seen:
            raise ValueError(f"duplicate known-red entry for {test_id}")
        seen.add(test_id)
        attribution = entry.get("attribution")
        if attribution not in KNOWN_RED_ATTRIBUTIONS:
            raise ValueError(
                f"{where} ({test_id}) attribution must be one of "
                + ", ".join(sorted(KNOWN_RED_ATTRIBUTIONS))
                + f"; got {attribution!r}"
            )
        note = entry.get("note")
        if not isinstance(note, str) or not note.strip():
            raise ValueError(f"{where} ({test_id}) needs a non-empty 'note'")
        message = entry.get("message")
        if not isinstance(message, str) or not message.strip():
            raise ValueError(
                f"{where} ({test_id}) needs a non-empty 'message': the failure text this"
                " entry stands for. Without it a different failure under the same test id"
                " would be attributed to the old note"
            )
    return data


def check_known_red(actual: dict, known: dict) -> dict:
    """Compare a run against the known-red ledger.

    Two directions, and both matter:

    * a failure that is not in the ledger is a **new** red and fails the gate - this is what
      stops the ledger from being a rubber stamp;
    * a ledger entry that is no longer red is **stale** and also fails, because a baseline that
      nobody prunes stops describing the project and starts hiding fixes;
    * a ledger entry whose test still fails but with a different message is **drifted** and also
      fails: the entry was accepted for one specific failure, and a new failure wearing the same
      test id is a new defect.

    Only **required** failures count. The parser records a native `skipped` result as
    `status="failed", required=false` (an optional test is skipped for its own reasons), and the
    gate's own exit code already ignores optional failures - so the ledger must too, or every
    optional skip would demand an attribution entry and a test that starts skipping would keep
    its stale entry forever.
    """
    by_id = {entry["testId"]: entry for entry in known["entries"]}
    failed = {
        t["id"]: t
        for t in actual["tests"]
        if t["status"] == "failed" and t.get("required", True)
    }
    attributed: list[dict] = []
    drifted: list[dict] = []
    for tid in sorted(failed):
        entry = by_id.get(tid)
        if entry is None:
            continue
        # An entry stands for one specific failure, so the text is compared as well as the id:
        # a known red that starts failing for a new reason is a NEW red, not the old one.
        observed = normalize_message(failed[tid].get("message", "") or "")
        expected = normalize_message(entry["message"])
        if observed == expected:
            attributed.append(
                {"id": tid, "attribution": entry["attribution"], "note": entry["note"]}
            )
        else:
            drifted.append(
                {
                    "id": tid,
                    "attribution": entry["attribution"],
                    "note": entry["note"],
                    "expected_message": expected,
                    "actual_message": observed,
                }
            )
    new_red = sorted(tid for tid in failed if tid not in by_id)
    stale = sorted(set(by_id) - set(failed))
    return {
        "attributed": attributed,
        "drifted": drifted,
        "new_red": new_red,
        "stale_entries": stale,
        "ok": not new_red and not stale and not drifted,
    }


def cmd_known_red(args: argparse.Namespace) -> int:
    known_path = args.file or os.path.join(
        os.path.abspath(os.path.join(os.path.dirname(__file__), "..")), "qa", KNOWN_RED_FILE
    )
    try:
        actual = load_summary(args.actual)
        validate_summary(actual)
        require_complete_actual(actual, "actual")
        known = load_known_red(known_path)
    except (ValueError, OSError) as exc:
        log(f"error: {exc}")
        return 2

    result = check_known_red(actual, known)
    result["actual"] = args.actual
    result["known_red_file"] = known_path
    print(json.dumps(result, indent=2, sort_keys=True))
    return 0 if result["ok"] else 1


def cmd_compare(args: argparse.Namespace) -> int:
    try:
        actual = load_summary(args.actual)
        baseline = load_summary(args.baseline)
        validate_summary(actual)
        validate_summary(baseline)
        require_complete_actual(actual, "actual")
        require_complete_actual(baseline, "baseline")
    except (ValueError, OSError) as exc:
        log(f"error: {exc}")
        return 2

    result = compare_summaries(actual, baseline)
    result["actual"] = args.actual
    result["baseline"] = args.baseline
    print(json.dumps(result, indent=2, sort_keys=True))
    return 0 if result["ok"] else 1


# --------------------------------------------------------------------------- #
# CLI
# --------------------------------------------------------------------------- #

def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="GameTest capture/compare gate (manual only).")
    sub = parser.add_subparsers(dest="command", required=True)

    run_parser = sub.add_parser("run", help="capture a candidate GameTest run")
    run_parser.add_argument("--report-dir", default=None, help="fresh report directory (auto if omitted)")
    run_parser.add_argument("--repo-root", default=None, help="repository root (default: parent of qa/)")
    run_parser.add_argument("--timeout", type=int, default=DEFAULT_TIMEOUT, help="positive seconds before killing the child group")
    run_parser.set_defaults(func=cmd_run)

    cmp_parser = sub.add_parser("compare", help="compare a current actual run against a prior complete run")
    cmp_parser.add_argument("--actual", required=True, help="current candidate summary.json")
    cmp_parser.add_argument("--baseline", required=True, help="prior complete actual summary.json")
    cmp_parser.set_defaults(func=cmd_compare)

    kr_parser = sub.add_parser("known-red", help="compare a run against the known-red attribution ledger")
    kr_parser.add_argument("--actual", required=True, help="current candidate summary.json")
    kr_parser.add_argument("--file", default=None, help="known-red ledger (default: qa/gametest-known-red.json)")
    kr_parser.set_defaults(func=cmd_known_red)
    return parser


def main(argv: list[str] | None = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)
    try:
        return args.func(args)
    except (ValueError, OSError) as exc:
        log(f"error: {exc}")
        return 2


if __name__ == "__main__":
    sys.exit(main())
