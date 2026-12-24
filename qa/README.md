# GameTest QA

This directory holds the on-demand (manual) GameTest evidence tooling. Nothing here
changes CI, adds scheduled triggers, or enables automatic runs. The CI workflow stays
`workflow_dispatch`-only; every command below is run by hand by a parent operator.

## Historical known-red baseline (provenance only)

`docs/archive/reports/data/P12-GAMETEST-KNOWN-RED-BASELINE.tsv` (schema v2) restores the
historical failure rows recorded against `baseline_commit = ab42e45d2` (2026-09-29)
with confirmation run `af7a98b705`. Source: PR339 and issue325
(<https://github.com/gt6-modern/gt6-modern/pull/339>,
<https://github.com/gt6-modern/gt6-modern/issues/325>).

These rows are **provenance only**: they document what was reportedly failing at that
time. They are **not** an allowlist, are not read by `qa/gametest_gate.py`, and must
never be used to suppress a new failure. The `classification` column records the
original triage **hypotheses**, not verified current product conclusions.

Ambiguity to keep in mind when reading that file:

- `heldcontainersrespectstackinventoryfullandcreativetransactions` was one of the 14
  restored historical rows, but that method name existed in two runtime classes, so the
  historical row does not identify which class failed. The current tree resolves this by
  giving each method a distinct descriptive prefix (`tap...`, `nozzle...`) - not a
  class-name prefix, a method-name prefix.
- The duplicated rain method (`openWarmRain...` in the smeltery and mixing-bowl classes)
  is an ambiguity discovered while restoring this baseline. It is **not** one of the 14
  historical rows; no historical TSV row names it.
- Historical `total_tests`/`red_count` values are provenance, not a target. Never compare
  against them.

## Native GameTest reporting (opt-in)

`org.gt6modern.neoforge.gametest.Gt6GameTestReportSubscriber` subscribes to
`ServerAboutToStartEvent` on the game event bus (the default for `@EventBusSubscriber`).
It only activates when the system property `gt6modern.gameTestReportDir` is set **and**
the current server is a GameTest server (`GameTestHooks.isGametestServer()`). It installs
the vanilla/native `JUnitLikeTestReporter` through a small composite so the default
`LogTestReporter` console logging is preserved, with full failure stacks added by the composite reporter.

Pass it through the existing `gameTest` run:

```
./gradlew :neoforge:runGameTest --no-daemon --console=plain \
    -Pgt6GameTestReportDir=/abs/fresh/dir
```

`-Pgt6GameTestReportDir` is translated to JVM `-Dgt6modern.gameTestReportDir` in the
existing `gameTest` run. The subscriber writes, into that directory:

- `discovered.tsv` - actual registry test IDs with their real `required` flag, sorted,
  unique, non-zero. Written before tests begin; refuses to overwrite prior evidence.
- `results.xml` - the native `JUnitLikeTestReporter` output.
- `COMPLETE` - written **only after** the native reporter's `finish()` returned
  successfully. Absence means the run is incomplete/truncated and cannot be trusted.

Full failure stack traces are emitted as log errors (`GameTest failed: <id>` with the
`Throwable` attached) and captured in the runner's `console.log`.

## Gate tooling

`qa/gametest_gate.py` (Python 3, stdlib only) has three commands: `run`, `compare` and
`known-red`. There is deliberately no `run --baseline`: capture and compare are separate
steps so the prior evidence stays immutable.

### run - capture a candidate

```
python3 qa/gametest_gate.py run \
    --report-dir /abs/fresh/candidate-A
```

- Launches exactly
  `./gradlew :neoforge:runGameTest --no-daemon --console=plain -Pgt6GameTestReportDir=<dir>`.
- If `--report-dir` is omitted a fresh unique directory is created under the OS temp dir
  (`tempfile.mkdtemp`).
- Captures console output and the raw subprocess exit status into `summary.json`.
- `--timeout` (default 1800 s, must be positive) terminates the whole child process
  group on timeout so no costly JVMs are left behind.
- Launcher start failures (e.g. missing `gradlew`) produce an invalid summary, never a
  Python traceback.
- No EULA/legal acceptance is performed. If the run stalls on a first-run prerequisite the
  timeout kills it and `console.log` points at the missing prerequisite.

A run is only valid if the native XML, `discovered.tsv`, and `COMPLETE` marker are all
present, IDs are unique, every registered test is accounted for exactly once, the native
whole-run console summary agrees with the report, and the raw process status is consistent
with the failures. The complete console remains in `console.log` and the summary. Any truncation, duplicate, missing/extra
ID, timeout, signal, nonstandard exit code, or missing marker is a hard failure regardless
of the exit code.

Normal red: every real required failure keeps the
process exit nonzero. Optional/skipped failures are recorded but do not by themselves
demand a nonzero exit. Optional failures remain visible in `summary.json`.

### Heap used for the full-catalog candidate

The B00 third-review captures on source `ba6b7f4` use an explicit 4 GiB JVM heap:

```sh
JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Xmx4g" \
  python3 qa/gametest_gate.py run --timeout 600 --report-dir /abs/fresh/candidate-A
```

Two default-heap attempts timed out during the native reload-lifecycle test. A
SIGQUIT dump showed the server actively rebuilding recipe domains, with the
approximately 2.43 GiB default heap 98% occupied and heavy GC activity. The same
unchanged source completed with 4 GiB. Keep RAM available for Gradle and the OS
as well; the recorded cloud host had about 9.7 GiB RAM. This is a documented
capture resource setting, not a production memory optimization or a waiver of
failed tests. The invalid attempts remain in the round-three evidence.

### compare - current candidate vs a prior complete actual run

```
python3 qa/gametest_gate.py compare \
    --actual /abs/fresh/candidate-B/summary.json \
    --baseline /abs/fresh/candidate-A/summary.json
```

- `--baseline` must be a **complete actual** `summary.json` from a prior run, never the
  historical TSV.
- Compares exact runtime IDs and assertion messages, never counts alone. The raw native
  message remains in the report. Comparison removes only the native leading structure
  origin `(x, y, z) ` because GameTestServer randomizes it between runs; coordinates
  inside the assertion remain significant. Same failure count with different identity fails.
- Reports: unexpected failures, missing test IDs, fixed failures, changed failures, and
  added passing tests.
- A changed failure message fails until reviewed (it is not auto-accepted).
- Missing baseline failed IDs are reported as missing, not as fixed. Fixed means the test
  was observed to pass.
- `compare` re-validates both summaries and their status/exit invariants itself;
  failed/crashed/truncated/optional-skewed data cannot be compared as green.

### known-red - the attributed-red ledger

```
python3 qa/gametest_gate.py known-red --actual /abs/fresh/candidate-A/summary.json
```

- Compares one captured run against `qa/gametest-known-red.json`, which lists the failures
  the project has decided to live with.
- Each entry pins `testId`, the `message` that failure produces, an `attribution`
  (`product-bug` / `stale-expectation` / `environment`) and a `note` saying why.
- Three things fail the command: a failure no entry covers (**NEW**), an entry whose test no
  longer fails (**STALE**), and an entry whose test still fails but with a different message
  (**DRIFTED**) - a known red that changes reason is a new defect wearing an old name.
- Only **required** failures count. The parser records a native `skipped` result as
  `status="failed", required=false`, and the gate's own exit code ignores optional failures,
  so an optional skip neither demands an entry nor keeps a stale one alive.
- Only the leading native `(x, y, z) ` position prefix is normalised away; everything else in
  the message is compared verbatim, so re-attributing a failure means editing the ledger in a
  reviewable commit.

## Python tests

```
python3 -m unittest discover -s qa/tests -p test_gametest_gate.py
python3 -m unittest discover -s qa/tests -p test_known_red_gate.py
```

These cover identity collisions, same-count replacement, missing vs fixed, changed
messages, truncated XML / missing marker, corrupt summary provenance/status, runner
nonzero/timeout behavior, required-failure-with-exit0 rejection, all-green-with-exit1
rejection, and signal rejection - all against small temporary fake launchers (no Gradle
invocation).

## Current candidate evidence

The restored historical TSV is not a current run. Capture the full candidate twice,
retain both report directories, and compare the two summaries. Classify every current
failed ID as product/test/environment (with evidence and owning B package) before
choosing a run as a reviewed baseline; unchanged failures are visible debt, not a
claim that gameplay passed. New or changed failures require investigation, not an
automatic baseline refresh. The flat GameTest server cannot replace the existing
normal-world or actual-server-restart acceptance scenarios.
