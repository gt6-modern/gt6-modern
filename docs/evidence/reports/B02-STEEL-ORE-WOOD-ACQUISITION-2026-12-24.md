# B02 steel ore and wood machine acquisition — 2026-12-24

Scope [#879](https://github.com/gt6-modern/gt6-modern/pull/879), product [#880](https://github.com/gt6-modern/gt6-modern/pull/880).
The [fixed legacy entries 1295–1319](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L1295-L1319)
define the following five tier-two source routes. The actual pre-change
dedicated-server diagnostic [#877](https://github.com/gt6-modern/gt6-modern/pull/877#issuecomment-8020926806)
paid the five corresponding Bronze controls, but each legal Steel grid lacked
a preview, TAKE and debit. The product adds only the five missing source grids,
not a replacement processing runtime or a claim of any alternative path.

| ID / host | Pinned rows | Exact pattern | Legal energy side |
| --- | --- | --- | --- |
| 20012 Steel Shredder | 1295 | GDG / hMw | left/right RU |
| 20022 Steel Crusher | 1301 | DMD / hSw | back KU |
| 20042 Steel Lathe | 1307 | TDS / dMG | bottom RU |
| 20052 Steel Sifter | 1313 | WxW / RMR / SwS | back KU |
| 20062 Steel Buzzsaw | 1319 | DGS / wMS | back RU |

All five use the source Steel family (steel, knightmetal, meteoric steel);
retain exact diamond plate/gem/tiny plate/dust distinctions, vanilla diamond
gem binding, and the Cobalt Brass Buzzsaw blade. The existing Bronze blade
family and all existing generated files are unchanged. Every machine's
recommended input is 128, with legal packet range 64–256.

## Actual paid workbench and processing evidence

On exact product `548d9af69059c6e8fd6de7e6ff793f66de5f3596`,
tree `026a95b6d28d2be1b14aa83429b9ccb36445e266`, the native server loaded
3,988 recipes (pre-change baseline 3,983). The real survival workbench
produced one machine for each of the five Bronze controls and five Steel
grids; preview consumed nothing, the TAKE consumed all specified material
slots, retained tools with exact container-craft wear (wrench 800, other
tools 400), and repeat TAKE yielded nothing. The five processing tests
placed exactly the obtained Steel machine, used its actual machine menu,
checked source-facing and rejected-side capability, accepted legal 128-unit
packets, measured the selected recipe, input/fluid and energy spend, and
collected each output once.

| Host | Selected recipe | Actual ticks and energy debit | Output |
| --- | --- | --- | --- |
| 20012 | gt6modern:shredder/copper_crushed_centrifuged_tiny | 16 × 16 RU = 256 | 1 tiny copper dust + 3 1/72 copper dust |
| 20022 | gt6modern:crusher/copper_ore | 128 × 16 KU = 2,048 | 2 crushed copper |
| 20042 | gt6modern:forming/woods/source_0241/oak_planks/variant_0/lathe | 16 × 16 RU = 256 | 2 oak sticks |
| 20052 | gt6modern:forming/handlers_62/copper | 1,536 × 16 KU = 24,576 | 3 copper dust |
| 20062 | gt6modern:forming/handlers_637/water/redstone_alloy | 256 × 32 RU = 8,192; 256 mB water | 8 redstone alloy tiny plates + 1 tiny dust |

All six native B02 cases saved unique lime terminal markers; driver, server
and launcher exited zero. See the [real processing receipt](https://github.com/gt6-modern/gt6-modern/pull/880#issuecomment-8022065757).
The same process ran three Solar controls which passed and reproduced a
separate pre-existing B03 roof-cache failure; that causal witness belongs to
[the B03 follow-up](https://github.com/gt6-modern/gt6-modern/pull/881),
not a B02 result or a claim that the whole native suite is green.

At exact updated head `3389dfe4a4a51f623eb780612153780b2db98390` /
tree `68535b3f8ef34093e5ca7e3d5aaf939c402a30b2` a fresh dedicated
server reran the baseline with six additional negative grids: substituting
a Bronze casing in each of the five Steel recipes and a Steel instead of
Cobalt Brass blade for the Buzzsaw. All six returned no preview, no payment
and no debit, then all ten legal grids still paid. Saved lime marker;
driver/server/launcher exit zero.
[Negative receipt](https://github.com/gt6-modern/gt6-modern/pull/880#issuecomment-8022300580).
The five processing methods and provider/recipe blobs did not change between
these two heads.

## Source, generation, Java and build evidence

The actual focused command passed 41/41 Java tests (four pinned legacy
source parity tests, 34 B02 provider tests, three B03 provider regression
tests); no failures, errors or skips. Official runData was run twice,
both exit zero: the first wrote exactly five previously absent generated
JSON files; second wrote zero. Existing tracked outputs, status snapshots,
and new output SHA-256 files were unchanged on the second invocation.
[Generation receipt](https://github.com/gt6-modern/gt6-modern/pull/880#issuecomment-8021613591).

Final exact combined source 4e8e19ed2aaf4f74ab4d40d1dd5ae53503fdfc75
(tree 8157c342b032594b073155bce42f61daaec9966e) passed the applicable full
Gradle test/build gate. Actual test partitions accounted for 3,374 non-NeoForge
valid results (2,938 core and three localization up-to-date on identical
inputs; 433 migration tests reexecuted), and 3,030 NeoForge cases across
586 distinct XML classes with zero duplicates, failure, error or skip.
Total **6,404**; the six isolated NeoForge groups exactly cover the
previously tested class inventory with the added source/provider assertions.
[Full Java receipt](https://github.com/gt6-modern/gt6-modern/pull/880#issuecomment-8025336157).

The subsequent full applicable build (test already executed in those
partitions; pinned Minecraft dependencies/assets already verified and reused)
exited zero at 07:44:14 UTC, 2m59s, 45 tasks (ten executed, 35 up-to-date).
Both runtime and sources JARs passed ZIP CRC; their SHA-256 values are
41a266ee75fbc8015d378f2063ace7cbcfdf2b78460aa4d09105cd50f2482b27
(runtime) and a13fafcfdc95446cf3a935ac7a3718015667ac910eca7cf09e2a66d6f7641741
(sources). Verified 9,610 packaged loot tables and 4,872 pixel-identical PXL
artifacts. [Actual build receipt](https://github.com/gt6-modern/gt6-modern/pull/880#issuecomment-8025421833).
The synced PR head 1421d7a801521ddaa0f9375ac48d8b60b5234626 differs
from this measured tree only in the already merged scope documents; the
three final evidence/reference paths do not change source or generated
test inputs.

## Boundary

Supplied registered assembly parts, legitimate tools, raw processing stock and
external energy are explicit fixtures. The endpoints are real source
acquisition and processing, not the full upstream production of every part,
all processing tiers, restart or multiplayer acceptance. B02 remains ACTIVE,
MP01 remains independent, and no previously waived long native gate is
reported as passed.
