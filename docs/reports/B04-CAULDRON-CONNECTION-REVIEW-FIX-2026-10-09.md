# B04 cauldron connection-arm review fix — 2026-10-09

Source commit: `21206d87241699016d6442d808a4b3298f7d5765`. Open WIP, no merge, not complete B04 delivery.

## Finding and change

[Codex P2](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4227081386) correctly identified that catalog fluid transport can fill vanilla cauldrons through its block-state path while the connection-arm predicate still required a fluid-handler capability. Vanilla empty/water cauldrons have no such handler.

CatalogTransportBlock now treats empty and water cauldrons as endpoints when per-channel capacity is at least334mB. Existing cover connection gates and loaded-neighbor lookup remain. The handler lookup is lazy and used only for non-cauldron neighbors; no forced endpoint capability query is added for cauldrons. Non-cauldron connectivity still requires the existing handler. Full water cauldrons retain the same geometrical endpoint classification; this does not change fluid acceptance or transfer semantics.

Exactly three paths changed: CatalogTransportBlock, new CatalogFluidPipeCauldronEndpointTest and one additional positive SOUTH arm assertion in the existing real cauldron GameTest. The published files were read back in full and matched approved SHA256/Git blobs. No selector/Hopper code is included.

## Current validation

- Transport focused suite: **113/113 PASS**, zero failure/error/skip; includes five new endpoint unit tests with actual catalog capacities300/900/1800 and333/334 boundary checks, empty/water levels and non-cauldron capability behavior.
- Behavioral RED was **NOT_RUN**: the new helper does not exist on the old tree, so test-only compilation failure would not be evidence of a behavioral failure.
- Added real native arm assertion was compiled but **NOT_RUN**. No current native success is claimed.
- Full test/build for this exact source subsequently **PASSed in5m52s, exit0**: **3480 Java XML tests**, zero failures/errors/skips. NeoForge1420 ran freshly; core1729, migration328 and localization3 were UP-TO-DATE. Content/locale/UI gates passed and all three changed source hashes remained unchanged. The preceding Python53 run applies to cf795f93 and is not described as rerun on this tree.

## Previous native attempts: final outcome

The preceding cf795f93 tree's complete637 native gate failed to complete twice: game heaps4GiB and3584MiB, Gradle256MiB. Both game processes exited137; neither produced the reporter COMPLETE marker or native results.xml, and both QA driver results were invalid/exit2. No native pass count can be established. Cause remains unconfirmed; lag warnings are not proof of out-of-memory. No further resource retries are planned under the same environment.

The preceding frozen source had19312 source and47370 generated hashes unchanged after those attempts. Earlier complete636/632 passed/4 required failures belongs only to af9d4c99, before the sensor/transport P2 fixes. The separate normal-terrain/restart supplemental gates remain NOT_RUN after execution control-session interruption; earlier QA server shutdown was not confirmed. These evidence boundaries remain explicit.

This source review is requested while automated validation continues. Review threads are not formally marked resolved. Client visual acceptance is outside the user's requested scope; static connection/packet correctness remains in scope.
