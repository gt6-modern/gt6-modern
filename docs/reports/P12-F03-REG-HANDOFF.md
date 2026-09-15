# P12-F03-REG Handoff — salt-family content registration (t101)

## What needs to happen
Register 10 materials in the core starter registry (SaltFamilyMaterials.java already exists as a starting point), fix cascading asset/test coverage, and unlock the Mixer hydration + Electrolyzer water-electrolysis recipe slices.

## Starting point
- Branch: `agent/agents-steam/p12-f03-chem` (rebased onto latest main)
- `SaltFamilyMaterials.java` exists as untracked (contains 10 Material constants with DUST_FORMS tags)
- Generator at HEAD already has `"drying"` in ALLOWED_FLUID_RECIPE_MAPS
- Generator does NOT yet have `"mixer"` or `"drying"` in ALLOWED_GENERALIZED_RECIPE_MAPS
- Generator does NOT yet have the salt materials in HAND_WRITTEN_CORE_MATERIALS

## Materials to register (from MT.java, pinned 3703e403)
| Material | MT id | Notes |
|---|---|---|
| sodium | 110 | alkali, SET_ROUGH, tint 0,0,150 |
| potassium | 190 | alkali, SET_ROUGH, tint 250,250,250 |
| silicon | 140 | metalloid, SET_COPPER, tint 60,60,80 |
| manganese_dioxide | 9126 | Pyrolusite, SET_DULL, 50,50,70 |
| lithium_hydroxide | 8032 | dustelec, SET_CUBE, 222,202,250 |
| magnesium_chloride | 8018 | oredustdcmp, SET_CUBE, 235,235,250 |
| bischofite | 9221 | oredustdcmp, SET_ROUGH, 99,104,118 |
| calcium_sulfate | 8274 | dustdcmp, SET_CUBE, 240,220,210 |
| sodium_sulfate | 8270 | dustdcmp, SET_CUBE, 190,190,140 |
| sodium_carbonate | 8013 | dustdcmp, SET_FINE, 230,230,230 |

All need: DUST_FORMS tag (for dust/small_dust/tiny_dust/block_dust variants), MORTAR_GRINDABLE where legacy has MORTAR.

## Steps
1. Create SaltFamilyMaterials.java with Material constants (RgbaColor needs 4 args including alpha 255)
2. Register in StarterMaterials.createRegistry()
3. CompleteStoneLayerMaterials: stone already has DUST_FORMS ✓ (committed)
4. Generator: ALLOWED_GENERALIZED_RECIPE_MAPS += "mixer", "drying"; HAND_WRITTEN_CORE_MATERIALS += the 10 material names
5. StarterMaterialTextureCatalog: add texture set profiles (METALLIC fallback like other complete-layer materials)
6. StarterTranslations: add zh_cn names to ZH_CN_FORM_REVIEWED_MATERIAL_NAMES:
   - sodium=钠, potassium=钾, silicon=硅, manganese_dioxide=二氧化锰
   - lithium_hydroxide=氢氧化锂, magnesium_chloride=氯化镁
   - bischofite=水氯镁石, calcium_sulfate=硫酸钙
   - sodium_sulfate=硫酸钠, sodium_carbonate=碳酸钠
7. Run datagen (runData) — generates ~40 new dust items
8. Run full tests — expect count assertion updates needed
9. Create batch-010 (16 mixer hydration rows) and batch-011 (13 electrolyzer water rows)
10. runData double run (written:0)

## Test count updates needed
- StarterMaterialsTest: registry size += 10
- ChemistryMaterialsTest: registry size += 10
- StarterMaterialTextureCatalogTest: profiles.size() += 10
- StarterRegistrationPlanTest: variant count += 40
- MaterialFormTagResolverTest: tag count += 40
- AssetCoverageLockTest / FormIconAssetsTest: should pass after datagen

## Known blockers (NOT yet resolved)
- oxygen/deuterium/tritium fluids EXIST in catalog (confirmed by probe) but are
  in alias-only rows without full material bindings — electrolyzer water rows
  need these resolved first
- Distillery has ZERO machine rows — all Distillery recipes blocked until
  machines are registered

## Environment notes
- `.wt/f02` is the dedicated worktree
- `legacy-reference/src` junction to main checkout may need re-creation
- bash/WSL is sandboxed on this machine; use PS scripts or Docker for builds
- GRADLE_USER_HOME=E:\src\gt6-modern\.gradle-ci-home
- _JAVA_OPTIONS='-Djava.io.tmpdir=E:\src\gt6-modern\.wt\f02\.tmp'
