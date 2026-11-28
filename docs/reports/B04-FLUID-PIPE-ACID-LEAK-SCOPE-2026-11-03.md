# B04 catalog fluid-pipe acid leakage — scope proposal

Documentation-only proposal, base main `9d510b0cef7adfc0461447ffec627ac64b835def`. Scope branch `agent/dot/b04-acid-leak-scope-20261103` was stacked on #574 head `2563c380254a7d444e9f4c6e5aed7f882ab88f26` to preserve B03's CLAIMS change. #574 subsequently merged as main `b7c91a324f9a916aa6162003fb3053215ec89655`; a future scope PR should target main. Product branch would be `agent/dot/b04-acid-leak-20261103`. Independent ordinary scope review/merge and parent handoff precede all product edits. No B04 completion claim.

## Source contract

Pinned GT6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:279–337`, samples each originally occupied channel once; magic, gas, plasma, acid then overtemperature and distribution run in that order. Magic remains gated and excluded here. For initial acid in a non-acid-proof pipe, trash up to 16 mB remaining, count actual trash, fizz and apply 2 chemical damage in box(-1,-1,-1,+2,+2,+2), then roll 1/100; on success trash all channels, set to air and return. Independent acid proof suppresses that branch, never gas or heat. If a gas branch empties the original acid sample, source still performs acid effect and roll with zero further trash. Initially empty channels do not trigger acid.

`gregapi/util/UT.java` applyChemDamage and isWearingFullChemHazmat: living, alive, exact legacy skeleton class immune; creative immune; four equipment slots independently belong to HAZMATS_CHEM (mixing accepted membership is valid). Source applies chemical damage and poison amplifier 1 for 200 ticks plus any existing poison duration, independent of the hurt return. Pinned `gregtech/loaders/a/Loader_Tools.java` puts every BIOCHEMGAS and UNIVERSAL piece into the chemical set. Modern already registers `standalone_armor_hazmat_biochemgas_{head,chest,legs,boots}` and corresponding universal pieces. Legacy `DamageSourceChem` does not bypass armor and has a localized-equivalent chemical-accident death message. Scope a dedicated data-driven damage type and EN/ZH translation, never bumble's armor bypass. No optional cross-mod armor is claimed.

## Actual fluid and transaction boundary

`LegacyTapFluidClassification` and existing real FluidTap/FluidNozzle tests identify `gt6modern:sulfuric_acid` (liquid acid) and `gt6modern:carbon_trioxide` (acid GAS); use both real registered identities with component-bearing stacks. Source acquisition is outside this stage. Verify catalog magic classification before admission; retain magic guard and all other machines' policies. Remove only acid admission guard for catalog pipes.

Reuse existing full-component `TransferSession`, `EnderGarbageFluidPool`, `leakChannel` and `recoverRemovalRemainder`. Committed debit only advances throughput. A rejected nonempty debit is restored exactly and must not count as a successful leak/effect/roll; a successful preceding gas leak that leaves no remainder remains an acid branch effect/roll. Never confuse these zero cases. This rejection is a modern ownership adaptation, not a legacy condition.

On corrosion roll, recover every remaining channel before replacing host with air; rejected recovery must leave the host intact and not mark disposal as throughput. Prevent onRemove neighbor flush/double deposit; preserve current-host/stale-handler, duplicate-tick, physical unload, components, retained/prefix temperature and overtemperature behavior. Do not add ownership queues or modify the pool.

## Exact nineteen proposed product paths

1. `core/src/main/java/org/gt6modern/core/transport/NativeTransportRuntime.java`
2. `core/src/test/java/org/gt6modern/core/transport/NativeTransportRuntimeTest.java`
3. `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java`
4. `neoforge/src/main/java/org/gt6modern/neoforge/transport/ChemicalPipeDamage.java`
5. `neoforge/src/main/resources/data/gt6modern/damage_type/chemical_pipe.json`
6. `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
7. `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
8. `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
9. `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
10. `migration/generated/community-translation-reconciliation.json`
11. `migration/generated/localization-qa.json`
12. `migration/generated/reviewed-content-manifest.json`
13. `neoforge/src/test/java/org/gt6modern/neoforge/transport/B04FluidPipeAcidLeakRuntimeTest.java`
14. `neoforge/src/test/java/org/gt6modern/neoforge/transport/ChemicalPipeDamageResourceTest.java`
15. `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04FluidPipeAcidLeakGameTests.java`
16. `docs/LEGACY_MAPPING.md`
17. `docs/PARITY_MATRIX.md`
18. `docs/DECISIONS.md`
19. `docs/reports/B04-FLUID-PIPE-ACID-LEAK-STAGE-2026-11-03.md`

Only bounded death-message key addition is permitted in StarterTranslations and the corresponding two generated locale catalogs plus zh_cn coverage metadata and the three derived migration reports; preserve all other keys and coordinate those shared paths and the B00-held aggregate outputs before product work. ChemicalPipeDamage is a narrow effect/protection and damage-source helper, not a general new damage framework; chemical_pipe damage type is a resource under the existing damage-type datapack. Other approved paths are limited to this stage. If actual source/test inspection demands another path, stop and register a revised scope first.

## Verification and gates

- Real baseline red tests for actual acid capability rejection and missing acid branch; retain raw failures and distinguish deliberate branch-disabled controls.
- Deterministic 1/4/9 channels: sulfuric acid and carbon trioxide; non-acid controls; independent proofs; gas 8 then acid 16, samples 1/8/9/16/24/greater; component identity, zero-remainder effects, throughput, transactional rejection and retry, duplicate tick.
- Real native entities: exact in/out range, regular armor, biochem/universal/mixed/partial equipment, creative and exact skeleton counterpart, poison duration extension/amplifier and normal hurt cooldown. Validate data-driven damage type, armor semantics and translated EN/ZH death messages.
- Controlled 1/100 corrosion success/failure, existing overheat independent RNG/order, all-channel recovery, blocked pool leaves block intact, no neighbor flush/double credit, side-by-side gas/plasma/overheat/removal regressions. Natural ticker and actual chunk eviction/reconstruction must check stale handlers, full components and D171. Do not call chunk eviction a JVM restart.
- Java 21 complete `./gradlew test` and `./gradlew build`, applicable focused/native tests, and twice datagen with zero second-run diff for locale/coverage files, followed by separate reviewed-content generation and verification of all three derived migration outputs; source-bound logs/XML, per-method reachability and duplication report. Disclose full GameTest NOT_RUN and #569 independently.
- Preserve #520/#561/#568 assets/registration, #574 B03 ownership and all other claims. Claims and decision writes are parent-serialized; no Lead/tint, acid chemistry acquisition, magic/Thaumcraft, foam, other container policies, B12 or MP01.

This proposed scope is not implementation evidence. The executor currently reports no usable environment; no local worktree, datagen or test has been run for this proposal. Fresh worktree/branch and ownership inspection remains mandatory before product handoff; do not claim it complete.
