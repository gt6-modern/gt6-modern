// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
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
    void replacementRejectsVanillaCoalOreWhileTrackingTheCoalFamilyVeinOres() {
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
            NamespacedId.parse("minecraft:coal_ore"),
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
        // Site materials outside the small-ore
        // catalog keep failing small placement and fall through, mirroring
        // the legacy oreSmall registration surface.
        org.junit.jupiter.api.Assertions.assertEquals(
            377,
            WorldgenAuditPolicy.GT6_REPLACEMENT_ORES.size()
        );
        // T127G task 9 (D096): the six spring fluid-body blocks are tracked
        // alongside the ores so the audit digest covers spring generation.
        org.junit.jupiter.api.Assertions.assertEquals(
            6,
            WorldgenAuditPolicy.GT6_SPRING_FLUID_BODIES.size()
        );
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
            NamespacedId.parse("minecraft:lapis_ore"),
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
}
