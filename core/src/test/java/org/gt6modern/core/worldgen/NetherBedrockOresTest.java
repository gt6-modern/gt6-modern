// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/**
 * T127G-W-I2 (D100): the 39 Nether bedrock-ore registrations locked verbatim
 * - the 33 GEN_FLOOR members duplicated into the Nether slice (CS.java L966
 * GEN_FLOOR includes GEN_NETHER) followed by the six pure-Nether entries
 * (Loader_Worldgen.java L758-L763, flowerless constructor).
 */
class NetherBedrockOresTest {
    @Test
    void catalogKeepsLegacyRegistrationOrderAndValues() {
        List<BedrockOreDefinition> definitions = NetherBedrockOres.catalog()
            .definitions();
        assertEquals(39, definitions.size());

        // The 33 GEN_FLOOR members first, in the shared legacy L725-L757
        // order with the same constructor values as the Overworld slice.
        assertEntry(definitions.get(0), "diamond", 128000, "diamond", "B", 6);
        assertEntry(definitions.get(1), "tungstate", 96000, "tungstate", "B", 7);
        assertEntry(definitions.get(2), "ferberite", 96000, "ferberite", "B", 7);
        assertEntry(definitions.get(3), "wolframite", 96000, "wolframite", "B", 7);
        assertEntry(definitions.get(4), "stolzite", 96000, "stolzite", "B", 7);
        assertEntry(definitions.get(5), "scheelite", 96000, "scheelite", "B", 7);
        assertEntry(definitions.get(6), "huebnerite", 96000, "huebnerite", "B", 7);
        assertEntry(definitions.get(7), "russellite", 96000, "russellite", "B", 7);
        assertEntry(definitions.get(8), "pinalite", 96000, "pinalite", "B", 7);
        assertEntry(definitions.get(9), "uraninite", 60000, "uraninite", "A", 5);
        assertEntry(definitions.get(10), "pitchblende", 60000, "pitchblende", "B", 5);
        assertEntry(definitions.get(11), "gold_a", 32000, "gold", "A", 0);
        assertEntry(definitions.get(12), "gold_b", 32000, "gold", "B", 2);
        assertEntry(definitions.get(13), "cooperite", 16000, "cooperite", "A", 6);
        assertEntry(definitions.get(14), "copper", 16000, "copper", "B", 3);
        assertEntry(definitions.get(15), "monazite", 16000, "monazite", "A", 9);
        assertEntry(definitions.get(16), "powellite", 14000, "powellite", "A", 7);
        assertEntry(definitions.get(17), "bastnasite", 8000, "bastnasite", "A", 9);
        assertEntry(definitions.get(18), "arsenopyrite", 8000, "arsenopyrite", "B", 0);
        assertEntry(definitions.get(19), "redstone", 7000, "redstone", "B", 4);
        assertEntry(definitions.get(20), "vanadium", 6000, "vanadium_pentoxide", "A", 7);
        assertEntry(definitions.get(21), "galena", 6000, "galena", "A", 1);
        assertEntry(definitions.get(22), "coal", 5000, "coal", "A", 7);
        assertEntry(definitions.get(23), "graphite", 5000, "graphite", "A", 7);
        assertEntry(definitions.get(24), "stibnite", 4000, "stibnite", "B", 1);
        assertEntry(definitions.get(25), "hematite", 4000, "hematite", "A", 7);
        assertEntry(definitions.get(26), "sphalerite", 3000, "sphalerite", "A", 3);
        assertEntry(definitions.get(27), "smithsonite", 3000, "smithsonite", "A", 3);
        assertEntry(definitions.get(28), "pentlandite", 3000, "pentlandite", "A", 4);
        assertEntry(definitions.get(29), "saltpeter", 3000, "niter", "A", 7);
        assertEntry(definitions.get(30), "bauxite", 2000, "bauxite", "A", 7);
        assertEntry(definitions.get(31), "cassiterite", 2000, "cassiterite", "A", 7);
        assertEntry(definitions.get(32), "chalcopyrite", 2000, "chalcopyrite", "A", 2);
        // The six pure-Nether entries (L758-L763): flowerless, indicator
        // rocks only.
        assertPure(definitions.get(33), "voidquartz", 4000, "void_quartz");
        assertPure(definitions.get(34), "glowstone", 4000, "glowstone");
        assertPure(definitions.get(35), "gloomstone", 4000, "gloomstone");
        assertPure(definitions.get(36), "efrine", 2000, "efrine");
        assertPure(definitions.get(37), "netherquartz", 2000, "nether_quartz");
        assertPure(definitions.get(38), "firestone", 8000, "firestone");

        for (BedrockOreDefinition definition : definitions) {
            assertTrue(definition.enabledByDefault());
            assertTrue(definition.indicatorRocks());
        }
        assertTrue(NetherBedrockOres.catalog().isBiomeAgnostic());
    }

    @Test
    void catalogMatchesOnlyTheNether() {
        // Even a fully winning roll source matches nothing outside the Nether
        // (the Overworld keeps rolling its own catalog and digest).
        assertTrue(NetherBedrockOres.catalog()
            .roll(location("minecraft:overworld"), alwaysZero()).isEmpty());
        assertTrue(NetherBedrockOres.catalog()
            .roll(location("minecraft:the_end"), alwaysZero()).isEmpty());
        assertEquals(39, NetherBedrockOres.catalog()
            .roll(location("minecraft:the_nether"), alwaysZero()).size());
    }

    /**
     * D100: legacy WD.waterLevel is Y=31 in the skyless Nether (WD.java
     * L429-L430) - the explicit trail upper bound the modern feature passes
     * to the planner; 1.21.1's getSeaLevel() carries no Nether definition.
     */
    @Test
    void netherWaterLevelIsTheLegacyThirtyOne() {
        assertEquals(31, NetherWorldgenSemantics.WATER_LEVEL);
        // Sanity mirror of the legacy branch: the overworld lane uses 62
        // (hasNoSky ? 31 : 62).
        assertFalse(NetherWorldgenSemantics.WATER_LEVEL == 62);
    }

    /** Trails with a Nether water level of 31 stay inside the floor band. */
    @Test
    void plannerTrailsStopAtTheNetherWaterLevel() {
        BedrockOreDefinition definition = NetherBedrockOres.catalog()
            .definitions().get(38); // firestone, 8000
        var deposit = BedrockOrePlacementPlanner.plan(
            definition, 0, NetherWorldgenSemantics.WATER_LEVEL,
            new java.util.Random(602214076000L)::nextInt
        );
        assertTrue(deposit.blocks().stream()
            .anyMatch(block -> block.kind()
                == BedrockOrePlacementPlanner.BlockKind.SMALL_ORE));
        assertTrue(deposit.blocks().stream().allMatch(block -> block.y() < 31));
    }

    private static void assertEntry(
        BedrockOreDefinition definition,
        String path,
        int probability,
        String material,
        String palette,
        int meta
    ) {
        assertEquals(NamespacedId.parse("gt6modern:nether_bedrock/" + path),
            definition.id());
        assertEquals(probability, definition.probabilityPerChunk());
        assertEquals(MaterialId.gt6Modern(material), definition.primaryMaterial());
        assertEquals(
            palette.equals("A")
                ? BedrockOreDefinition.IndicatorFlower.Palette.FLOWERS_A
                : BedrockOreDefinition.IndicatorFlower.Palette.FLOWERS_B,
            definition.indicatorFlower().palette()
        );
        assertEquals(meta, definition.indicatorFlower().meta());
    }

    private static void assertPure(
        BedrockOreDefinition definition,
        String path,
        int probability,
        String material
    ) {
        assertEquals(NamespacedId.parse("gt6modern:nether_bedrock/" + path),
            definition.id());
        assertEquals(probability, definition.probabilityPerChunk());
        assertEquals(MaterialId.gt6Modern(material), definition.primaryMaterial());
        assertEquals(
            BedrockOreDefinition.IndicatorFlower.Palette.NONE,
            definition.indicatorFlower().palette()
        );
    }

    private static WorldgenLocation location(String dimension) {
        return new WorldgenLocation(
            NamespacedId.parse(dimension),
            java.util.Set.of(),
            NamespacedId.parse("minecraft:plains"),
            java.util.Set.of()
        );
    }

    private static BedrockOreCatalog.ChunkRollSource alwaysZero() {
        return bound -> 0;
    }
}
