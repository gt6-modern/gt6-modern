// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.OreVeinId;
import org.junit.jupiter.api.Test;

class WorldgenAuditPolicyTest {
    private static final NamespacedId OVERWORLD = NamespacedId.parse(
        "minecraft:overworld"
    );
    private static final NamespacedId PLAINS = NamespacedId.parse("minecraft:plains");
    private static final WorldgenAuditBounds BOUNDS = new WorldgenAuditBounds(
        0,
        0,
        0,
        0,
        -64,
        320
    );

    @Test
    void vanillaBaselineRequiresVanillaOreAndRejectsGt6Ore() {
        WorldgenDistributionAccumulator valid = accumulator(
            WorldgenAuditMode.VANILLA_BASELINE
        );
        valid.recordOre(
            0,
            16,
            0,
            NamespacedId.parse("minecraft:iron_ore"),
            PLAINS
        );
        assertDoesNotThrow(() -> WorldgenAuditPolicy.requireValid(valid.snapshot()));

        WorldgenDistributionAccumulator invalid = accumulator(
            WorldgenAuditMode.VANILLA_BASELINE
        );
        invalid.recordOre(
            0,
            16,
            0,
            NamespacedId.parse("gt6modern:iron_ore"),
            PLAINS
        );
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> WorldgenAuditPolicy.requireValid(invalid.snapshot())
        );
        assertTrue(exception.getMessage().contains("vanilla_baseline_contains_gt6"));
    }

    @Test
    void replacementRequiresGt6OreAndVeinIdentityWithZeroVanillaOre() {
        WorldgenDistributionAccumulator valid = accumulator(
            WorldgenAuditMode.GT6_REPLACEMENT
        );
        valid.recordOre(
            0,
            -16,
            0,
            NamespacedId.parse("gt6modern:deepslate_iron_ore"),
            PLAINS
        );
        valid.recordVein(new WorldgenVeinIdentity(
            0,
            0,
            OreVeinId.gt6Modern("starter_iron"),
            9L
        ));
        assertDoesNotThrow(() -> WorldgenAuditPolicy.requireValid(valid.snapshot()));

        WorldgenDistributionAccumulator invalid = accumulator(
            WorldgenAuditMode.GT6_REPLACEMENT
        );
        invalid.recordOre(
            0,
            -16,
            0,
            NamespacedId.parse("minecraft:deepslate_iron_ore"),
            PLAINS
        );
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> WorldgenAuditPolicy.requireValid(invalid.snapshot())
        );
        assertTrue(exception.getMessage().contains("replacement_contains_vanilla"));
        assertTrue(exception.getMessage().contains("replacement_contains_no_gt6"));
        assertTrue(exception.getMessage().contains("replacement_contains_no_gt6_vein"));
    }

    @Test
    void replacementAlsoRejectsRawMetalBlocksFromVanillaNoiseVeins() {
        WorldgenDistributionAccumulator invalid = accumulator(
            WorldgenAuditMode.GT6_REPLACEMENT
        );
        invalid.recordOre(
            0,
            16,
            0,
            NamespacedId.parse("minecraft:raw_copper_block"),
            PLAINS
        );

        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> WorldgenAuditPolicy.requireValid(invalid.snapshot())
        );
        assertTrue(exception.getMessage().contains("vanilla_noise_vein_raw_block"));
    }

    @Test
    void replacementRejectsNonSourceVanillaDeepCoalWhileTrackingTheCoalFamilyVeinOres() {
        // T127G W-A1 (D088): vanilla coal features are removed, so their blocks must
        // be absent; the GT6 coal-family/bauxite/ilmenite ore blocks are tracked and
        // satisfy the replacement gate.
        WorldgenDistributionAccumulator valid = accumulator(
            WorldgenAuditMode.GT6_REPLACEMENT
        );
        valid.recordOre(
            0,
            32,
            0,
            NamespacedId.parse("gt6modern:lignite_ore"),
            PLAINS
        );
        valid.recordOre(
            1,
            32,
            0,
            NamespacedId.parse("gt6modern:bauxite_ore"),
            PLAINS
        );
        valid.recordVein(new WorldgenVeinIdentity(
            0,
            0,
            OreVeinId.gt6Modern("starter_lignite"),
            9L
        ));
        assertDoesNotThrow(() -> WorldgenAuditPolicy.requireValid(valid.snapshot()));

        WorldgenDistributionAccumulator invalid = accumulator(
            WorldgenAuditMode.GT6_REPLACEMENT
        );
        invalid.recordOre(
            0,
            -16,
            0,
            NamespacedId.parse("gt6modern:deepslate_iron_ore"),
            PLAINS
        );
        invalid.recordVein(new WorldgenVeinIdentity(
            0,
            0,
            OreVeinId.gt6Modern("starter_iron"),
            9L
        ));
        invalid.recordOre(
            1,
            16,
            0,
            NamespacedId.parse("minecraft:deepslate_coal_ore"),
            PLAINS
        );
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> WorldgenAuditPolicy.requireValid(invalid.snapshot())
        );
        assertTrue(
            exception.getMessage().contains("replacement_contains_vanilla_overworld_coal_ore")
        );
    }

    @Test
    void netherGoldIsRejectedFromBothOverworldModes() {
        WorldgenDistributionAccumulator accumulator = accumulator(
            WorldgenAuditMode.VANILLA_BASELINE
        );
        accumulator.recordOre(
            0,
            16,
            0,
            NamespacedId.parse("minecraft:iron_ore"),
            PLAINS
        );
        accumulator.recordOre(1, 16, 0, WorldgenAuditPolicy.NETHER_GOLD_ORE, PLAINS);

        assertThrows(
            IllegalStateException.class,
            () -> WorldgenAuditPolicy.requireValid(accumulator.snapshot())
        );
    }

    @Test
    void replacementRejectsVanillaGemOresAndTracksEveryDerivedGt6OreBlock() {
        // T127G task 4 (D089): the vanilla diamond/lapis/redstone features are
        // removed with the legacy gem veins, and GT6_REPLACEMENT_ORES is derived
        // from the core material registry (ORE_FORMS families x 2 hosts).
        assertTrue(
            WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
                NamespacedId.parse("gt6modern:diamond_ore")
            )
        );
        assertTrue(
            WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
                NamespacedId.parse("gt6modern:deepslate_thorium_ore")
            )
        );
        assertTrue(
            WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
                NamespacedId.parse("gt6modern:netherrack_small_efrine_ore")
            )
        );
        assertTrue(
            WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
                NamespacedId.parse("gt6modern:gravel_small_red_jasper_ore")
            )
        );
        // T127G task 6 (D092 + final ruling): the 7 small-ore primaries (incl.
        // ORE_FORMS for pyrite/sulfur) plus zinc/bismuth extraTags and the 20
        // GEN_GEMS flag materials (incl. peridot) extend the derived set to
        // 109 ORE_FORMS families x 2 hosts + 57 small-ore materials x 2;
        // T127G task 8 (D094) adds 8 stone-layer ore primaries (117 x 2 +
        // 114 = 348); task 9 (D096) adds 5 inline-site primaries
        // (122 x 2 + 114 = 358); task 11 (D098) registers nikolite and adds
        // the 5 registered GEN_GEMS primaries to the small-ore catalog
        // (123 x 2 + 126 = 372). D099 adds the Efrine normal-host pair and
        // exactly three Netherrack small carriers (372 + 2 + 3 = 377).
        // D100 (W-I2) adds the five pure-Nether bedrock primaries' host
        // pairs (128 families x 2) plus the Nether bedrock catalog's 38
        // normal Netherrack carriers and 36 further small Netherrack
        // carriers (Efrine's and Niter's already existed): 377 + 10 + 38
        // + 36 = 461.
        // D122 (W-END; renumbers the void predeclared D103): the four End
        // materials and platinum (ORE_FORMS extraTags) grow the family set
        // to 133 (133 x 2 = 266) and add 9 endstone small carriers plus
        // 14 endstone normal carriers: 461 + 10 + 9 + 14 = 494.
        // The merged gem, fluorite and stone-site slices bring the active
        // SMALL_ORE producer union to 125 materials, hence 250 gravel/sand
        // carriers. Together with their reviewed normal and small host pairs,
        // the complete replacement set contains 920 block identities. P12-F02
        // registers four missing ore-processing byproducts with ORE_FORMS
        // (Kaolinite, Alumina, Arsenic, Aluminium Hydroxide), adding two host
        // blocks each and bringing the total to 928.
        // Complete stone-layer materials extend the normal ore domain. Check
        // their actual audited carrier identities rather than freezing the
        // unrelated normal-family registry's aggregate size.
        for (String material : java.util.List.of("chalk", "bone", "dominican_amber",
            "perlite", "diatomite", "alunite", "mirabilite", "trona",
            "vermiculite", "mica", "biotite")) {
            assertTrue(WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
                NamespacedId.parse("gt6modern:" + material + "_ore")));
            assertTrue(WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
                NamespacedId.parse("gt6modern:deepslate_" + material + "_ore")));
        }
        for (var vein : org.gt6modern.core.worldgen.StarterOverworldOreVeins.catalog().definitions()) {
            for (var material : vein.materials().distinctMaterials()) {
                for (String host : java.util.List.of("", "deepslate_", "gravel_", "sand_")) {
                    assertTrue(WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
                        NamespacedId.parse("gt6modern:" + host + material.value().path() + "_ore")));
                }
            }
        }
        assertTrue(WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
            NamespacedId.parse("gt6modern:sand_small_onyx_black_ore")
        ));
        assertTrue(WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
            NamespacedId.parse("gt6modern:sand_small_amazonite_ore")
        ));
        assertTrue(WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
            NamespacedId.parse("gt6modern:gravel_small_copper_ore")
        ));
        assertTrue(WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
            NamespacedId.parse("gt6modern:sand_small_endium_ore")
        ));
        assertTrue(WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
            NamespacedId.parse("gt6modern:sand_small_yellow_jasper_ore")
        ));
        assertTrue(WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
            NamespacedId.parse("gt6modern:gravel_small_ferberite_ore")
        ));
        assertTrue(WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
            NamespacedId.parse("gt6modern:sand_small_hawk_s_eye_ore")
        ));
        // T127G task 9 (D096): the six spring fluid-body blocks are tracked
        // alongside the ores so the audit digest covers spring generation.
        org.junit.jupiter.api.Assertions.assertEquals(
            6,
            WorldgenAuditPolicy.GT6_SPRING_FLUID_BODIES.size()
        );
        // W-I3a/D101 red clay and W-I3b/D102 Nether racks are generated
        // decoration blocks and must participate in the deterministic audit
        // digest; vanilla lava stays intentionally untracked because it is
        // shared with vanilla Nether.
        org.junit.jupiter.api.Assertions.assertEquals(
            48,
            WorldgenAuditPolicy.GT6_DECOR_BLOCKS.size()
        );
        assertTrue(WorldgenAuditPolicy.GT6_DECOR_BLOCKS.contains(
            NamespacedId.parse("gt6modern:red_clay")
        ));
        assertTrue(WorldgenAuditPolicy.ALL_TRACKED_ORES.contains(
            NamespacedId.parse("gt6modern:red_clay")
        ));
        assertTrue(WorldgenAuditPolicy.GT6_DECOR_BLOCKS.contains(
            NamespacedId.parse("gt6modern:nether_rock_indicator")
        ));
        assertTrue(WorldgenAuditPolicy.ALL_TRACKED_ORES.contains(
            NamespacedId.parse("gt6modern:nether_rock_indicator")
        ));
        assertTrue(WorldgenAuditPolicy.GT6_DECOR_BLOCKS.contains(
            NamespacedId.parse("gt6modern:nether_crystal_tetrahedrite")
        ));
        assertFalse(WorldgenAuditPolicy.ALL_TRACKED_ORES.contains(
            NamespacedId.parse("minecraft:lava")
        ));
        assertTrue(
            WorldgenAuditPolicy.ALL_TRACKED_ORES.contains(
                NamespacedId.parse("gt6modern:watergeothermal")
            )
        );
        assertTrue(
            WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
                NamespacedId.parse("gt6modern:deepslate_cassiterite_ore")
            )
        );
        assertTrue(
            WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
                NamespacedId.parse("gt6modern:small_malachite_ore")
            )
        );
        assertTrue(
            WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.contains(
                NamespacedId.parse("gt6modern:deepslate_small_pyrite_ore")
            )
        );

        WorldgenDistributionAccumulator invalid = accumulator(
            WorldgenAuditMode.GT6_REPLACEMENT
        );
        invalid.recordOre(
            0,
            -16,
            0,
            NamespacedId.parse("gt6modern:deepslate_iron_ore"),
            PLAINS
        );
        invalid.recordVein(new WorldgenVeinIdentity(
            0,
            0,
            OreVeinId.gt6Modern("starter_iron"),
            9L
        ));
        invalid.recordOre(
            1,
            0,
            0,
            NamespacedId.parse("minecraft:deepslate_lapis_ore"),
            PLAINS
        );
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> WorldgenAuditPolicy.requireValid(invalid.snapshot())
        );
        assertTrue(
            exception.getMessage().contains("replacement_contains_vanilla_overworld_gem_ore")
        );
    }

    /**
     * T127G-W-I2 (D100): Nether-window stance - vanilla Nether ores are
     * untracked/allowed, the Overworld vanilla families must stay absent,
     * GT6_REPLACEMENT needs GT6 carriers but no vein identities.
     */
    @Test
    void netherWindowsAllowVanillaNetherOreAndRequireOnlyGt6Carriers() {
        WorldgenDistributionAccumulator replacement = netherAccumulator(
            WorldgenAuditMode.GT6_REPLACEMENT
        );
        replacement.recordOre(
            0, 16, 0, WorldgenAuditPolicy.NETHER_GOLD_ORE, PLAINS);
        replacement.recordOre(
            1, 16, 0, NamespacedId.parse("gt6modern:netherrack_glowstone_ore"),
            PLAINS);
        assertDoesNotThrow(() -> WorldgenAuditPolicy.requireValid(replacement.snapshot()));

        WorldgenDistributionAccumulator empty = netherAccumulator(
            WorldgenAuditMode.GT6_REPLACEMENT
        );
        empty.recordOre(
            0, 16, 0, WorldgenAuditPolicy.NETHER_GOLD_ORE, PLAINS);
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> WorldgenAuditPolicy.requireValid(empty.snapshot())
        );
        assertTrue(exception.getMessage().contains("replacement_contains_no_gt6_ore"));

        WorldgenDistributionAccumulator baseline = netherAccumulator(
            WorldgenAuditMode.VANILLA_BASELINE
        );
        baseline.recordOre(
            0, 16, 0, NamespacedId.parse("gt6modern:netherrack_small_niter_ore"),
            PLAINS);
        assertTrue(WorldgenAuditPolicy.violations(baseline.snapshot())
            .contains("vanilla_baseline_contains_gt6_replacement_ore"));

        WorldgenDistributionAccumulator vanillaLeak = netherAccumulator(
            WorldgenAuditMode.GT6_REPLACEMENT
        );
        vanillaLeak.recordOre(
            0, 16, 0, NamespacedId.parse("gt6modern:netherrack_coal_ore"), PLAINS);
        vanillaLeak.recordOre(
            1, 16, 0, NamespacedId.parse("minecraft:iron_ore"), PLAINS);
        assertTrue(WorldgenAuditPolicy.violations(vanillaLeak.snapshot())
            .contains("nether_contains_vanilla_overworld_metal_ore"));
    }

    @Test
    void unsupportedAuditDimensionFailsClosed() {
        WorldgenDistributionAccumulator end = new WorldgenDistributionAccumulator(
            WorldgenAuditMode.GT6_REPLACEMENT,
            1L,
            // D122 made the_end audited; the fail-closed example uses an
            // genuinely unsupported dimension instead.
            NamespacedId.parse("minecraft:the_moon"),
            "b".repeat(64),
            BOUNDS,
            32
        );
        end.recordOre(
            0, 16, 0, NamespacedId.parse("gt6modern:netherrack_glowstone_ore"),
            PLAINS);
        assertTrue(WorldgenAuditPolicy.violations(end.snapshot())
            .contains("audit_dimension_unsupported"));
    }

    private static WorldgenDistributionAccumulator netherAccumulator(
        WorldgenAuditMode mode
    ) {
        return new WorldgenDistributionAccumulator(
            mode,
            1L,
            NamespacedId.parse("minecraft:the_nether"),
            "b".repeat(64),
            new WorldgenAuditBounds(0, 0, 0, 0, 0, 128),
            32
        );
    }

    private static WorldgenDistributionAccumulator accumulator(WorldgenAuditMode mode) {
        return new WorldgenDistributionAccumulator(
            mode,
            1L,
            OVERWORLD,
            "b".repeat(64),
            BOUNDS,
            32
        );
    }

    /**
     * T127G-W-END (D122; PR #41 R1 finding 3): the End audit window follows
     * the D100 Nether stance (no vanilla Overworld ore family may leak) and,
     * unlike the Nether, must carry at least one migrated ORE_END vein
     * identity in replacement mode.
     */
    @Test
    void endWindowRequiresGt6CarriersAndAVeinIdentityInReplacementMode() {
        NamespacedId end = WorldgenAuditPolicy.END_DIMENSION;
        assertTrue(WorldgenAuditPolicy.AUDITED_DIMENSIONS.contains(end));

        WorldgenDistributionAccumulator valid = new WorldgenDistributionAccumulator(
            WorldgenAuditMode.GT6_REPLACEMENT,
            1L,
            end,
            "b".repeat(64),
            BOUNDS,
            32
        );
        valid.recordOre(0, 48, 0, NamespacedId.parse("gt6modern:end_stone_naquadah_ore"), PLAINS);
        valid.recordVein(new WorldgenVeinIdentity(
            0,
            0,
            OreVeinId.gt6Modern("end/naquadah"),
            9L
        ));
        assertDoesNotThrow(() -> WorldgenAuditPolicy.requireValid(valid.snapshot()));

        WorldgenDistributionAccumulator noVein = new WorldgenDistributionAccumulator(
            WorldgenAuditMode.GT6_REPLACEMENT,
            1L,
            end,
            "b".repeat(64),
            BOUNDS,
            32
        );
        noVein.recordOre(0, 48, 0, NamespacedId.parse("gt6modern:end_stone_naquadah_ore"), PLAINS);
        assertThrows(
            IllegalStateException.class,
            () -> WorldgenAuditPolicy.requireValid(noVein.snapshot())
        );

        WorldgenDistributionAccumulator leaked = new WorldgenDistributionAccumulator(
            WorldgenAuditMode.GT6_REPLACEMENT,
            1L,
            end,
            "b".repeat(64),
            BOUNDS,
            32
        );
        leaked.recordOre(0, 48, 0, NamespacedId.parse("minecraft:iron_ore"), PLAINS);
        assertThrows(
            IllegalStateException.class,
            () -> WorldgenAuditPolicy.requireValid(leaked.snapshot())
        );
    }
}
