# Task 11 Review — VERIFIER (independent)

- Subject: branch agent/dsh-glm/t127g-w-closeout, commits 7f921d42 (code) + e66db190 (CLAIMS, HEAD), diff base origin/main (f4f4376).
- Reviewer had no part in implementation. All checks below were independently re-run on this machine unless marked otherwise.

## A. Spec compliance (brief, item by item)

| Brief requirement | Verdict |
|---|---|
| 1. Every deferred item ruled into one of PHASE_13_COMPAT / DEFERRED-MACHINE / DEFERRED-MATERIAL / migratable | PASS — 217 items, each with category/ruling/legacyRef/rationale; spot-checked 20 across all four rulings |
| 2. Machine-readable ledger + idempotent generator in tools/migration/scripts/ | PASS — migration/generated/t127g-deferred-adjudication.json + generate-t127g-deferred-adjudication.ps1 |
| 3. AncientDebris gate-inversion explicitly ruled | PASS — cond-ore.small.ancientdebris PHASE_13_COMPAT, parity-by-absence; gate '!IL.Ancient_Debris.exists()' verified at Loader_Worldgen.java L852 (GEN_NETHER/GEN_MARS noted) |
| 4. DECISIONS D098 + PARITY_MATRIX + LEGACY_MAPPING + CLAIMS | PASS — present and consistent (see I-2 for one line-number slip in D098 prose) |
| 5. gradle test build green | PASS — cleanTest test exit 0, BUILD SUCCESSFUL (first run largely UP-TO-DATE/FROM-CACHE via gradle build cache, inputs unchanged; see M-3) |
| Boundary: no new worldgen beyond MIGRATED_NOW 6 | PASS — diff adds exactly nikolite + 5 GEN_GEMS small ores (57 to 63 entries); audit +781 ore blocks consistent |
| core no MC imports | PASS — grep 'import net.minecraft|net.neoforged' over core/src/main/java = 0 |

## B. Independent reproduction (all re-run by verifier)

1. Generator double-run: two runs byte-identical (SHA 5f130a6c... under pwsh 7.6.5; the exact committed/claimed hash aa2227f1e39d4f88ec0bf98bed09a49de251346dee4a343ec211ff91edb9e6e8 reproduces under Windows PowerShell 5.1, verified). 217 items; per-ruling MIGRATED_NOW 6 / DEFERRED-MATERIAL 48 / DEFERRED-MACHINE 12 / PHASE_13_COMPAT 151 (=217).
2. Assert liveness: patched expected count 23 to 22 in a temp copy -> "ADJUDICATION ASSERT FAILED: conditional-gated small ores: expected 22, measured 23", exit 1, ledger untouched. Asserts are live, not dead.
3. runData idempotent: two runData executions; neoforge/src/generated/resources tree hash 35ae861024e7f78735acb864262df1526e91c301c9424b5e59c9fe34daded4fe — exactly the claimed hash — and git status of the generated tree clean (zero writes on re-run).
4. Worldgen audit (pwsh 7, defaults = seed 602,214,076,000, 169 chunks x 2): status passed; first/second_deterministic_digest both 1e5c265f5ae7f5f4fd044399f837f6cb1be6296a3cddfba12fbd996961ebb09b, exact_digest_match true, total_delta 0; GT6 ore blocks 353,587 (claim 352,806 -> 353,587, +781), vanilla_tracked_ore_blocks 0, spring bodies 3,336, decor 103,819, configuration digest 2e6f3b0f... unchanged. All hard gates green.

## C. Ledger spot-checks vs legacy-reference@3703e403 (commit pin verified)

~20 items sampled across categories, all legacy line refs confirmed in source:

- ore.small.nikolite L875: '!MT.Nikolite.mHidden', (10,40,4), GEN_OVERWORLD... OK; modern smallOre("nikolite", -54, -24, 4) = y-64 remap OK.
- GEN_GEMS loop L878 (T, 5, 250, 1, GEN_GEMS) OK; the 5 gems' ids/order verified: sapphire 8304 (MT L1380), green_sapphire 8305, topaz 8306 (L1425), blue_topaz 8307 (L1426), tanzanite 8308 (L1427), peridot 8311 (L1435), amethyst 8313 (L1436) — modern insertion order is legacy-id-ascending OK; OverworldSmallOres has exactly 63 smallOre( entries OK.
- MT.Nikolite L1541: uumMcfg Sodalite 5/Cu 3/SiO2 1/Ar 1, heat(1500,3000), RGBA(60,180,200,255) — matches SmallOreMaterials.NIKOLITE verbatim; tags ORE_FORMS+DUST_FORMS; Ar unregistered per D081 precedent OK (legacy aliases Electrotine/Teslatite not ported per T120 policy OK).
- ancientdebris gate L852 OK (see I-2 re D098 prose).
- Dolomite: L297 confirmed as first Dolomite layer add; plan's L300 is MT.Bone — implementer's plan-drift correction is correct OK.
- pylon pair py-manganese_dioxide / py-pyrolusite both DEFERRED-MATERIAL @ L484 OK (2 items, D097(b) two materials — implementer's second plan correction correct; 36+7+3+2=48 OK).
- deepslate slots L98-L103 all match source line content (Salt/Nikolite/DE/HEXx2/MET) OK.
- hexorium bedrock conditional L772 OK; niter L849 pure-GEN_NETHER OK; pit.clay.red default F L594 OK; tc_shimmerleaf L718 GEN_TWILIGHT OK; stonelayers umbrella L59 foreign-dim-only OK; CS.java L966 GEN_FLOOR membership includes GEN_NETHER OK.
- default-disabled = 8 = 3 template/pit refs + 5 center.* (biomes/streets/nexus/beacon/testing, confirmed in worldgen-audit.json) OK.
- stoneLayerAdds 123 confirmed in worldgen-audit.json; grouped locks 96/31/85 internally consistent (27+96=123; 9+31=40; 71+85=156 — the 71/27/9 figures match tasks 8/9 CLAIMS) OK as disclosed count-locks, not per-site enumeration.
- Flag census 61 (25 registered / 36 deferred) asserted in generator; Sugilite negative check present and live.

## D. Findings

### Important

- I-1: two wrong legacyRef.file paths in the ledger (generator section 21 machine-domain table).
  - mc-fluid-spring-te cites gregtech/tileentity/multiblocks/MultiTileEntityFluidSpring.java; actual path is gregtech/tileentity/misc/MultiTileEntityFluidSpring.java (LEGACY_MAPPING L118 already uses the correct path — generator-table typo). Line 77 is correct.
  - mc-bedrock-floor / mc-bedrock-flowers cite gregtech/worldgen/WorldgenOresBedrock.java; actual path is gregapi/worldgen/WorldgenOresBedrock.java (LEGACY_MAPPING L111 uses the correct path). Lines 141-142/147 are correct.
  - CONVENTIONS 3 requires exact file:line provenance; these two refs point at non-existent paths. Data/behavior and counts unaffected. Fix: correct the two path strings in the generator and regenerate (hash will change; update the D098 evidence hash in the same fix).

- I-2: D098 prose cites the ancient-debris gate as "L836" (twice, Decision and Legacy-behavior bullets). Actual: ore.small.ancientdebris gate is at L852 (the ledger is correct); L836 is ore.small.coltan. Document number error per WORKFLOW rule 9 (Important).

### Minor (deferred, non-blocking)

- M-1: LEGACY_MAPPING L113 range "small-ore gates L836-L875" starts at an unconditional entry (coltan); gates begin L837+.
- M-2: generator output is byte-stable per PowerShell version, but item ORDER differs between Windows PowerShell 5.1 and pwsh 7.6.5 (38 of 217 items reordered — Sort-Object on hashtable property; semantics identical, same multiset, all counts equal). Committed hash aa2227f1... is the PS 5.1 output. Recommend pinning the PS version in the script header or sorting on an explicit key so the hash is version-independent.
- M-3: verifier's first gradle run was largely UP-TO-DATE/FROM-CACHE (build cache); cleanTest run exited 0 with no test failures. Combined with implementer's two consecutive green runs this is adequate, but reports should state when the cache made runs cheap.
- M-4 (implementer improvement suggestions, technical content endorsed): audit-script directory guard brittle when build/worldgen-audit is absent; plan line-numbers should be rg-checked before delivery; CONVENTIONS 8 could note single-line PS invocations.

### Rulings on implementer's disclosed concerns

1. Plan-drift corrections (Dolomite L297; pylon = 2 items): both verified correct against source; taking source over plan is right. Endorsed.
2. Deepslate L99 nikolite slot grouped PHASE_13_COMPAT: disclosure is accurate (gate '!mHidden' is live and the material is now registered, so strictly the slot is actionable), but the grouped ruling with an explicit follow-up in D098 and the ledger rationale is a defensible scope boundary for this closeout batch; the deepslate-table completion batch should take it first. Accepted with follow-up.
3. zh_cn 尼古拉石 transliteration: reasonable provisional; deferring final terminology to T127H is the right call. Accepted with follow-up.

## Verdict

APPROVED_WITH_FOLLOWUPS

Independent reproduction of every headline claim succeeded (generator determinism + live asserts, runData idempotence hash, audit digest/counts). The two Important findings are provenance-reference typos in the ledger generator (I-1) and a wrong line number in D098 prose (I-2) — both one-line documentation/data fixes, no effect on behavior, counts, or parity; handle in a single small fix round or fold into the deepslate completion batch. No Critical findings. No merge/PR actions taken by the verifier.

## Fix round 1 re-verification (ADDRESSED)

Commit 0fc574a0 re-checked independently:
- I-1 ADDRESSED: ledger legacyRef.file now src/main/java/gregtech/tileentity/misc/MultiTileEntityFluidSpring.java and src/main/java/gregapi/worldgen/WorldgenOresBedrock.java; both paths verified to exist under legacy-reference@3703e403; ledger diff limited to exactly those 3 item paths; counts unchanged 6/48/12/151 (217).
- I-2 ADDRESSED: D098 now cites L852 in both spots; grep L836 over docs/DECISIONS.md = 0 hits.
- Generator double-run (Windows PowerShell 5.1) reproduces new SHA 55435a7aaa59a18fe27f2cf6ad41daea60733d24fe2bc67ce26cc3593a28b75f byte-identically; working tree clean after re-runs.
- Diff e66db190..0fc574a0 limited to the 4 expected files (ps1 generator, ledger, DECISIONS.md D098, task-11-report.md fix note).

Verdict after fix round 1: **APPROVED** (I-1/I-2 closed; Minor items M-1..M-4 remain deferred to the ledger for final review).
