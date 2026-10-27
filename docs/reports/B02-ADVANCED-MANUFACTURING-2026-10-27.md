# B02 advanced manufacturing dependency for B01 — 2026-10-27

Status: **ACTIVE, incomplete implementation checkpoint**. Scope PR #501 merged as
`ea320f3593460d3f3e104ab142a6f61c40c02300`, tree
`ca5a49bedcaf49f1297c470d89c2848f5cf7c905`, preserving all #510 changes.
This stage does not complete B01 or reactivate unrelated B02–B04 work.

## Implemented candidate

- Core immutable recipes preserve MultiItemTechnological source lines
  551/575/616/691/737/401/768 and outputs
  30000/30006/30106/30206/30306/11006/30502.
- Soldering alloy is 72 mB (U2); helium-neon is 1000 mB (U).
- Native green Ruby-processor and red platinum-wire lens options retain the
  existing recipe IDs/tag routes; catalysts physically require one lens and
  consume zero. No blanket lens material/color inference.
- Five source-shaped crafting recipes preserve paid tools, material identity,
  cable alternatives, circuit tiers and explicit non-mirroring.
- Production registration is additive in the two registered entry points.

## Newly proven prerequisite, not bypassed

Initial focused core execution found that the reviewed content catalog omits
RedstoneAlloy `plate_gem` and `plate_gem_tiny`. The required source L616 input
therefore fails fast; this checkpoint is **not runnable/ready for merge**.
The legacy OP.java L183 declares `bouleGt` with condition FALSE; L616 explicitly
forces it for Si, Ge, RedstoneAlloy and NikolineAlloy. L197 defines `plateGem` as
`And(Or(gem,bouleGt),PLATES)` and L199 defines `plateGemTiny` through `plateGem`.
The modern catalog includes RedstoneAlloy `boule_gt` and `plate` but omits both
crystalline plate forms. `LegacyFormContentCatalogGenerator.condition` currently
recurses into a referenced prefix's condition without its forced-generation
membership. The narrow prerequisite scope is registered for review in PR #512: use the
existing reviewed form-variant additions for only these two pairs, without a
broad generator rewrite. Its write window must merge before those edits; no substitute ingredient or fabricated native
item is introduced here. B00's prior completion is not retroactively reopened.

## Verification so far

- Baseline scope head426a13ac: full test/build5128 tests, zero failures/errors/skips;
  this is baseline evidence, not acceptance of these implementation changes.
- Candidate core compilation PASS; focused run10/13 tests PASS, with three
  advanced recipe tests failing initialization on the real missing input above.
  Native lens tests3/3 and original early-machine regression tests7/7 PASS.
- Candidate provider test2/2 PASS and platform compileJava/compileTestJava PASS.
- Source-parity tests written, not yet executed.
- Official runData twice PASS (46s each); first-run delta exactly the five
  registered recipes; second-run full51,692-file output SHA256 manifest delta
  zero (HashCache written0). The latest native GameTest code compiles.
- Three new native test files implement the actual manufacturing DAG, paid
  survival crafting, natural deposit tower, blocked output, physical unload
  and process-bound independent-restart checks. Native execution remains pending
  #512: BasicProcessingConfig also needs the two proven laserengraver and
  rollingmill map-name aliases. No test-side runtime override is used.
- Full final test/build, native manufacture, natural-bedrock and independent
  restart acceptance: **pending**.

## Acceptance boundary

The connected native stage must manufacture intermediates, controller, nine
heads and35dense titanium walls through actual machine ticks/capabilities and
paid survival crafting, then operate on natural bedrock and survive an independent
restart. Supplying refined inputs, production machines, tools and energy is an
explicit test fixture, **not full survival closure**. Actual upstream gaps remain:
helium/neon acquisition, titanium reduction, initial polymer production,
wirecutter/screwdriver and production-machine acquisition, plus acquired energy
integration. Each requires source-backed coordination; this report does not
claim any absent provider is implemented.
