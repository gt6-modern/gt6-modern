# B04 Pump/Vent catalog pipe GameTest contract — proposed bounded scope

Base `5decd0c5f9ef196a45566d679d891228f6cf5e21`; existing B04 owner GPTdot.
This is a correction of stale test expectations inside B04, not a new delivery
package or B04 completion. Registration must be reviewed and merged before the
product/test branch starts; the parent coordinates shared CLAIMS writes.

## Proposed exact implementation paths

1. `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04PumpCoverWorldGameTests.java`
2. `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04VentCoverWorldGameTests.java`
3. This report, for final source-bound validation evidence.

No runtime or other product path is authorized. The scope registration itself
also updates `docs/COORDINATION/CLAIMS.md` in the serialized parent window.
If a concrete product defect or additional write is discovered, stop and report
it before registering an expanded scope. Preserve other packages and claims.

## Behavioral boundary

Catalog pipe admission accepts compatible kinds independent of gas proof,
acid proof and overtemperature, while retaining magic proof. Real Pump phase 5
still transfers at most 250 mB; the pipe's same natural tick may leak gas or
acid or recover all remainder on corrosion/melting. Tests must establish real
admission and source debit and conserve each complete component-bearing payload
across source, surviving pipe and matching Ender Garbage fluid-pool delta. Allow
natural corrosion/melting without assuming destruction occurs or host persists;
verify recovered contents and cessation of further Pump input. Preserve gasproof
bronze and acidproof Infinity controls, magic gate, rollback and separate
Bronze drum/nozzle policy. Keep the separate original Bronze Vent lane.

## Verification

Use actual placed hosts, natural server ticks and source capabilities. Update
and uniquely identify the three Pump cases and directly related Vent case; test
natural execution, discovery and ID-to-structure binding. Run affected native
cases and relevant proof, gas, thermal, acid and removal regressions with isolated
world/ports; capture exact source head/tree, commands, each ID and real outcome.
Use Java 21 complete `test` and `build` as applicable; disclose all failures,
untested full GameTest and multiplayer coverage. A successful scope registration
is not implementation, native evidence or package completion.

## Isolated current-main baseline — 2026-11-04

Scope head `6149e4cac588aa20cd53d4e37147efa330066bb4`, tree
`f1f1804a3148743c13f9e8a246cd4a26f51740ca`, differs from main
`5decd0c5f9ef196a45566d679d891228f6cf5e21` only in this report and CLAIMS.
A separately located acceptance server/world used Java 21 and ports 25675/25685;
all cases below were individually launched, bound to their matching structure
metadata, and reached a red terminal marker. These are actual baseline failures,
not expected failures of a deliberately disabled branch:

| Native method ID | Baseline result |
| --- | --- |
| `b04pump_wood_pipe_rejects_overtemperature_lava` | FAIL: `original material proof admission 26002` |
| `b04pump_wood_pipe_rejects_gas_below_temperature_limit` | FAIL: `original material proof admission 26002` |
| `b04pump_bronze_pipe_rejects_acid` | FAIL: `original material proof admission 26122` |
| `b04vent_existing_catalog_gas_temperature_guards_and_separate_bronze_lane` | FAIL: `existing public/ANY handlers retain independent material contracts` |

Raw server, driver, exact commands, binding metadata and result receipts are under
`/workspace/b04-cover-evidence/` (`baseline-server.log`, `baseline-results.jsonl`,
`baseline-results-rebound.jsonl`, `baseline-driver.log`, and
`baseline-rebound-driver.log`). The first driver correctly captured the lava red
but failed to bind its next case because terrain raised the structure to Y=118;
that separate driver error is retained. Remaining cases were individually rebound
above terrain at Y=230 and their metadata and red markers recorded. The server
was then stopped. This baseline does not validate a repair or a full GameTest run.
