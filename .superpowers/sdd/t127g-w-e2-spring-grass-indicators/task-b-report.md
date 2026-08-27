## Task

T127G-W-E2-SPRING-GRASS-INDICATORS — Overworld fluid-spring indicator grass

## Changed

- Added pure-core `FluidSpringGrassPlanner`: six interior samples, exact top-down scan bounds and branch order, and all nine Boolean draws after each eligible center.
- Added the dedicated three-state `fluid_spring_indicator_grass` platform block and generated blockstate/models/locales.
- Wired the indicator planner immediately after `Gt6FluidSpringFeature.placeBody` using that same `Random` instance. Type 1 maps to yellow (legacy meta 4), type 2 to brown (meta 5), and type 3 to green (meta 0).

## Legacy references

- `legacy-reference/src/main/java/gregtech/loaders/b/Loader_Worldgen.java:L782-L788`
- `legacy-reference/src/main/java/gregtech/worldgen/WorldgenFluidSpring.java:L82-L100`
- `legacy-reference/src/main/java/gregapi/data/CS.java:L1694` and `legacy-reference/src/main/java/gregtech/blocks/BlockGrass.java:L70`: vanilla grass starts the set and GT grass adds itself.

## Behavior preserved

- All seven Overworld definitions retain their reviewed indicator types: four oils type 2, natural gas and lava type 1, geothermal water type 3.
- Body RNG draws complete before the same stream begins the six grass samples; each eligible center consumes exactly nine Boolean draws even when a neighboring cell is not plantable.
- Liquid/farmland stop; non-opaque/wood/leaves continue; other opaque and non-plantable contacts stop; exact vanilla grass and the dedicated indicator grass are replaceable.

## Intentional differences

- The modern dedicated state block represents the three legacy metadata values; its initial presentation uses vanilla textures rather than importing legacy art.

## Validation

- `:core:test --tests org.gt6modern.core.worldgen.FluidSpringGrassPlannerTest`: passed after the R1 literal six-sample, 12-coordinate-draw, 54-coin, 138..62 window, branch, and mutable-overlap checks.
- Java 21 was available at `C:\Users\45928\.gradle\jdks\eclipse_adoptium-21-amd64-windows.2`; the initial environment failure was only an unset `JAVA_HOME`/PATH.
- `:neoforge:runData --rerun-tasks`: passed; the second pass reported `written: 0`.
- `:neoforge:validateLocales`: passed (`3` catalogs, `12601` translations).
- Controller fresh combined focused core + `FluidSpringIndicatorGrassTest`: PASS (15 executed tasks). R5 adds the literal seed-912345 suffix and coordinate-map/coin event trace to that focused coverage.

## Documentation updated

- No shared mapping/decision/ledger document was edited: `tools/migration`, `migration/generated/t127g-deferred-adjudication.json`, `docs/DECISIONS.md`, and `docs/LEGACY_MAPPING.md` are externally owned/excluded.
- The deferred ledger's L641 spring-grass reference is known incorrect and intentionally left untouched, as directed.

## Risks / TODO

- Controller integration must later flip `mc-spring-grass`; this task deliberately does not edit the exclusive deferred ledger.
- Full NeoForge suite output is still pending at the time of this report update; focused core, datagen, and locale validation have executed.

## Next task

Controller-selected follow-up; do not begin it here.

## Self-assessment

1. Compliance: seven types ✅; same RNG after body ✅; six samples/bounds/nine coins/branch classes/mutable overlap and generated-resource locks ✅; no TE, finite fluid, Glowtus, external dimension, or ledger scope expansion ✅.
2. Deviation: no shared-document changes due to explicit exclusion.
3. Risk points: presentation remains intentionally placeholder-texture based; full-suite completion remains controller acceptance evidence.
4. Improvement: Java 21 setup is now documented and used for focused core/platform, locale, and datagen execution.
