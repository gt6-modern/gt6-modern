# B03 single-block boiler family — proposed functional stage

Base main `c66ee4c068c23fcfe80c7ab5a5535784f8612503`; GPTdot. Scope only:
independent review, merge and synchronization precede product writes. Product
branch: `agent/dot/b03-boiler-family-20261105`. B03 remains incomplete.

## Verified source and delivery

Pinned legacy `3703e40308c8c030763fd6297dea8b210d2a77b1`:
`gregtech/loaders/b/Loader_MultiTileEntities.java:551–579` registers 26
`MultiTileEntityBoilerTank` identities, ordinary 1200–1212 and strong 1250–1262.
Ascending ordinary output is 32,40,48,32,64,192,224,256,256,224,48,56,512 SU/t;
strong is four times its corresponding ordinary output. `gregapi/data/CS.java`
defines STEAM_PER_EU=2. `MultiTileEntityBoilerTank.readFromNBT2/onTick2` gives
water=4000 L, heat and steam capacities=output*10000, conversion cap=steam
capacity/2560, 80 HU/water and 160 steam/water before calcification. Cooling is
output*32 HU and output*64 steam; half/three-quarter pressure selects output
or twice output. Preserve 128-tick cooldown, 5000..10000 efficiency, distilled
water, UP-only push/no external drain, any-face HU, pressure/contact/break
hazards and inset 2..14 collision. Preserve live conversion/output/hazard order
and the existing restored-full-pressure precheck, generalized by identity.

Modern SteamBoiler/SurvivalSteamRuntime and MachineBlockEntity currently only
activate 1202. Current code, generated recipe outputs and runtime recipe sources
were searched: no boiler manufacturing output was found. Verify all 26 outputs
with executable recipe tests before adding; do not overwrite an existing recipe
or treat catalogue identity/assets as a missing registration. Existing art and
names stay; dynamic barometer art, chisel/plunger tooling and full upstream
material acquisition remain explicit later B03 work. This stage is runtime,
paid manufacture and lifecycle delivery, not complete boiler parity or B03 closure.

Manufacture uses exactly five corresponding double plates (ordinary) or dense
plates (strong), pattern ` P `/`PwP`/`PhP`, wrench and hard hammer, one output,
nonmirrored source crafting. Resolve ANY.Steel and ANY.W against existing
registered material groups; test every accepted member/form. Lead 1250 uses the
non-HBM base-content path: do not introduce optional HBM integration. Supplied
registered plates/tools/water/fuel in acceptance do not prove full upstream
survival acquisition. Preserve existing recipe bytes and other provider methods.

## Persistence and implementation boundary

Core owns identity parameters, conversion, cooling, pressure and snapshot
validation; NeoForge owns host dispatch, sided capabilities, world effects,
player feedback, paid crafting, NBT and cover preservation. Generalize the
existing engine rather than clone its state/persistence implementation.

Keep default SteamBoiler as Bronze 1202, its public snapshot constructor contract,
NBT kind `boiler_bronze`, and existing schema 1/2 load compatibility. New variants
must bind identity in their saved state and validate their own bounds atomically.
A maximum-output bound alone must never allow an overlarge small-boiler state.
Retain quarantined raw envelopes and recovery behavior. Old generic non-1202
saves must never promote generic energy to HU. Preserve generic saves with
nonzero or malformed energy as unreadable raw data (no paid data loss); migrate
only validated empty generic snapshots with identity and valid covers. Document
this transition and test stale handlers, cover preservation and clean recovery.

Do not change 1202 pressure/rates or historical acceptance. New family feedback
must show actual capacity rather than the hardcoded Bronze startup instructions;
keep the existing Bronze translation and add a parameterized family status key.

## Exact proposed product paths

Shared files are narrow hunks only; preserve all other owners and B04 foam.
No transport, registration or assets-provider write is requested. CLAIMS and
DECISIONS appends require coordinator serialization with B04 before writes.

- `core/src/main/java/org/gt6modern/core/machine/SteamBoiler.java`: family parameters and identity-bound state, preserving Bronze API.
- `core/src/test/java/org/gt6modern/core/machine/SteamBoilerFamilyTest.java`: all 26 identities and quantitative boundaries.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/SurvivalSteamRuntime.java`: boiler constructor, pressure precheck and NBT only; no fuel changes.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`: constructor dispatch and boiler generic-save migration only.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`: survival predicate, boiler collision and status message only.
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/SteamBoilerFamilyRuntimeTest.java`: host/capability/serialization/cover/shape/feedback tests.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B03BoilerFamilyGameTests.java`: actual crafted hosts, water/heat/steam transfers, save/reload, hazards and natural tick acceptance.
- `neoforge/src/main/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProvider.java`: one boiler recipe method plus invocation only.
- `neoforge/src/test/java/org/gt6modern/neoforge/data/B03BoilerManufacturingRecipeProviderTest.java`: exact outputs/inputs/ANY membership and double-run stability.
- `neoforge/src/test/java/org/gt6modern/neoforge/data/B03LiquidMotorManufacturingRecipeProviderTest.java`: update exact generated directory set/count, preserving motor assertions.
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B03BoilerFamilySourceParityTest.java`: pinned identities, output arithmetic and recipes.
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`: one new parameterized status key in en_us/zh_cn.
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `docs/reports/B03-BOILER-FAMILY-STAGE.md`: source/test/method reachability and limitations.
- `docs/DECISIONS.md`: independent boiler identity/migration transition entry only, after coordinator handoff.
- `docs/LEGACY_MAPPING.md`: append only this 26-identity stage.
- `docs/PARITY_MATRIX.md`: append only this stage, explicitly partial.
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1200.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1201.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1202.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1203.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1204.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1205.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1206.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1207.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1208.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1209.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1210.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1211.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1212.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1250.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1251.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1252.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1253.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1254.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1255.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1256.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1257.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1258.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1259.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1260.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1261.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_1262.json`

## Validation and coordination

Local tree clean, one worktree at base; no unpublished local branches found.
Twelve open PRs inspected; #537 overlaps CLAIMS only and remains deferred.
#520/#561/#568 asset/registration work remains untouched. B04 foam proceeds on
its own branch; no boiler product path grants whole-file ownership or a B04
write. Obtain coordinator handoff of shared documentation/translation hunks
before implementation; concurrent scope branches integrate sequentially.

Run source/parameter/unit tests for all identities, exact pressure and cooling
boundaries, identity swap/rejected NBT, generic migration and old 1202 regressions.
Actual recipe matching/paid TAKE must consume five plates and tool durability,
then place/use that result. Native acceptance covers ordinary and strong hosts,
real fuel/heat/water/steam consumers, save/reload and restored pressure hazards;
unit tests cover all 26 and negative sides/fluids/simulation. Preserve existing
SurvivalSteam, HOT and burning-box tests. Run Java21 `./gradlew test` and
`./gradlew build`, double generation zero diff, relevant native tests, latest-head
ordinary @Codex review and required CI. Resolve findings and conflicts before
merge. Do not claim full-suite native, MP01 or whole B03 completion.

Scope changes only this report and CLAIMS; it reports no new test pass. Any
additional necessary file requires scope amendment and shared-window agreement.


## Narrow recipe-count test amendment — 2026-11-06

The existing `B02ToolManufacturingRecipeProviderTest.generatesExactSourceBackedChainAndStableSecondRun` asserts 48 total provider outputs. Adding this stage's 26 boiler recipes necessarily changes that aggregate to 74 while the existing B02 subdirectory count remains 31. The implementation must verify the actual provider output count when executable validation is available; these are static expectations, not a new test pass.

Add exactly `neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java` to this stage's write window, limited to that total-output assertion. Preserve all existing source, ingredient, result, B02 count and byte-stability assertions. Do not edit the test until this amendment has independent ordinary review, is merged, and is synchronized locally. No additional production or generated path is granted. Existing #594 implementation continues only within its already merged window; this amendment reports no product/test execution.
