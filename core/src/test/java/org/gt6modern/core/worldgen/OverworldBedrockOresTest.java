// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/**
 * T127G task 5 (D091): the 33 unconditional GEN_FLOOR bedrock-ore
 * registrations (Loader_Worldgen.java L725-L757) locked verbatim.
 */
class OverworldBedrockOresTest {
    @Test
    void catalogKeepsLegacyRegistrationOrderAndValues() {
        List<BedrockOreDefinition> definitions = OverworldBedrockOres.catalog()
            .definitions();
        assertEquals(33, definitions.size());

        // Loader_Worldgen.java L725-L757 in order: path, probability (1/N per
        // chunk), primary material, flower palette, flower meta.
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
        // L743: legacy symbol ore.bedrock.stibnite carries the Arsenopyrite
        // primary (duplicate-name quirk kept as data, id disambiguated).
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

        for (BedrockOreDefinition definition : definitions) {
            assertTrue(definition.enabledByDefault());
            assertTrue(definition.indicatorRocks());
        }
        assertTrue(OverworldBedrockOres.catalog().isBiomeAgnostic());
    }

    @Test
    void catalogMatchesOnlyTheOverworld() {
        WorldgenLocation nether = location("minecraft:the_nether");
        // Nether membership of the legacy GEN_FLOOR lists is a D091 deferral:
        // even a fully winning roll source matches nothing outside Overworld.
        assertTrue(OverworldBedrockOres.catalog().roll(nether, alwaysZero()).isEmpty());
    }

    @Test
    void rollFollowsRegistrationOrderAndZeroDrawWins() {
        // Every draw zero: all 33 definitions win, in registration order.
        List<BedrockOreDefinition> all = OverworldBedrockOres.catalog()
            .roll(location("minecraft:overworld"), alwaysZero());
        assertEquals(
            OverworldBedrockOres.catalog().definitions().stream()
                .map(BedrockOreDefinition::id).toList(),
            all.stream().map(BedrockOreDefinition::id).toList()
        );
        // All draws probability-1 (i.e. non-zero): nobody wins.
        assertTrue(
            OverworldBedrockOres.catalog()
                .roll(location("minecraft:overworld"), alwaysMaximum()).isEmpty()
        );
    }

    @Test
    void everyDefinitionIsReachableUnderAFixedSeedSweep() {
        // A deterministic roll sweep proves each ultra-rare entry (up to
        // 1/128000) can win; the shared draw order stays registration order.
        // 2,000,000 chunks give the rarest entry ~15.6 expected wins
        // (never-winning odds ~1.6e-7), keeping the test deterministic in
        // seed yet robust.
        Set<String> winners = new HashSet<>();
        WorldgenLocation overworld = location("minecraft:overworld");
        java.util.Random random = new java.util.Random(602_214_076_000L);
        for (int chunk = 0; chunk < 2_000_000; chunk++) {
            for (BedrockOreDefinition definition : OverworldBedrockOres.catalog()
                .roll(overworld, random::nextInt)) {
                winners.add(definition.id().path().substring("bedrock/".length()));
            }
        }
        assertEquals(
            OverworldBedrockOres.catalog().definitions().stream()
                .map(definition -> definition.id().path()
                    .substring("bedrock/".length()))
                .collect(java.util.stream.Collectors.toSet()),
            winners
        );
    }

    @Test
    void duplicateIdsAreRejected() {
        BedrockOreDefinition first = OverworldBedrockOres.catalog().definitions().get(0);
        BedrockOreDefinition duplicate = new BedrockOreDefinition(
            first.id(), true, 128000, first.primaryMaterial(), true,
            first.indicatorFlower(), first.placementScope()
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new BedrockOreCatalog(List.of(first, duplicate))
        );
    }

    @Test
    void plannerMirrorsTheLegacyMuffinShape() {
        // Scripted rolls: every draw is zero, so every position of the floor
        // footprint becomes FLOOR_LARGE, the muffin bands fully populate, and
        // the worm trail walks +X until it exits the chunk.
        BedrockOreDefinition definition = OverworldBedrockOres.catalog()
            .definitions().get(32);
        BedrockOrePlacementPlanner.PlannedDeposit deposit =
            BedrockOrePlacementPlanner.plan(
                definition, -64, 63, bound -> 0
            );
        List<BedrockOrePlacementPlanner.PlannedBlock> blocks = deposit.blocks();

        // Floor: 36 footprint blocks + 1 forced center block, all FLOOR_LARGE
        // with draw 0 (legacy switch case 0).
        long floorLarge = blocks.stream()
            .filter(block -> block.kind() == BedrockOrePlacementPlanner.BlockKind.FLOOR_LARGE)
            .count();
        assertEquals(37, floorLarge);
        assertTrue(blocks.stream().allMatch(block -> block.localX() >= 0
            && block.localX() <= 15 && block.localZ() >= 0 && block.localZ() <= 15));
        assertTrue(blocks.stream()
            .filter(block -> block.y() == -64)
            .allMatch(block -> block.localX() >= 5 && block.localX() < 11
                && block.localZ() >= 5 && block.localZ() < 11));

        // Muffin: band offsets tD1/tD2 (legacy L198-199) at floorY+1..+6 with
        // kind ORE (draw 0 in the muffin switch).
        List<int[]> bands = List.of(
            new int[] {4, 12}, new int[] {2, 14}, new int[] {1, 15},
            new int[] {0, 16}, new int[] {2, 14}, new int[] {5, 11}
        );
        int expectedMuffin = 0;
        for (int[] band : bands) {
            expectedMuffin += (band[1] - band[0]) * (band[1] - band[0]);
        }
        long muffinOre = blocks.stream()
            .filter(block -> block.kind() == BedrockOrePlacementPlanner.BlockKind.ORE)
            .count();
        assertEquals(expectedMuffin, muffinOre);
        assertTrue(blocks.stream()
            .filter(block -> block.kind() == BedrockOrePlacementPlanner.BlockKind.ORE)
            .allMatch(block -> block.y() >= -63 && block.y() <= -58));

        // Trail: with every draw zero, each of the 5+0 trails starts at (5,5)
        // and walks +X (case 0) until x >= 15, placing SMALL_ORE along the way
        // and terminating the walk at the chunk edge. Review round 1: trails
        // must be floorY-anchored — the first trail block sits exactly at
        // floorY + 7 (directly above the muffin top at floorY + 6), never at
        // the legacy absolute Y 7 — and every trail block stays below seaLevel.
        assertTrue(blocks.stream()
            .anyMatch(block -> block.kind() == BedrockOrePlacementPlanner.BlockKind.SMALL_ORE
                && block.localZ() == 5));
        // Y anchoring (review round 1): the trail loop starts at floorY + 7.
        // Under all-zero draws the legacy skip rule (`nextInt(3) != 0` places,
        // draw 0 skips) suppresses every non-edge placement, and the walk
        // reaches localX == 15 after 10 steps — so each of the 5 trails places
        // exactly one edge block at (15, floorY + 16, 5) = (15, -48, 5), never
        // at the legacy absolute-Y positions (the pre-fix bug would have put
        // them at y 7..16).
        List<BedrockOrePlacementPlanner.PlannedBlock> trailBlocks = blocks.stream()
            .filter(block -> block.kind() == BedrockOrePlacementPlanner.BlockKind.SMALL_ORE)
            .toList();
        assertEquals(5, trailBlocks.size());
        assertTrue(trailBlocks.stream()
            .allMatch(block -> block.localX() == 15
                && block.y() == -48 && block.localZ() == 5));
        assertTrue(trailBlocks.stream()
            .allMatch(block -> block.y() >= -57 && block.y() < 63));
        assertFalse(trailBlocks.stream()
            .anyMatch(block -> block.y() >= 0 && block.y() <= 16));

        // Determinism: same rolls, same plan.
        assertEquals(
            deposit,
            BedrockOrePlacementPlanner.plan(definition, -64, 63, bound -> 0)
        );
    }

    private static void assertEntry(
        BedrockOreDefinition definition,
        String path,
        int probability,
        String material,
        String palette,
        int flowerMeta
    ) {
        assertEquals(
            NamespacedId.parse("gt6modern:bedrock/" + path), definition.id()
        );
        assertEquals(probability, definition.probabilityPerChunk());
        assertEquals(MaterialId.gt6Modern(material), definition.primaryMaterial());
        assertEquals(
            BedrockOreDefinition.IndicatorFlower.Palette.valueOf(
                "FLOWERS_" + palette
            ),
            definition.indicatorFlower().palette()
        );
        assertEquals(flowerMeta, definition.indicatorFlower().meta());
        assertTrue(definition.placementScope().matches(location("minecraft:overworld")));
        assertFalse(definition.placementScope().matches(location("minecraft:the_nether")));
    }

    private static BedrockOreCatalog.ChunkRollSource alwaysZero() {
        return bound -> 0;
    }

    private static BedrockOreCatalog.ChunkRollSource alwaysMaximum() {
        return bound -> bound - 1;
    }

    private static WorldgenLocation location(String dimension) {
        return new WorldgenLocation(
            NamespacedId.parse(dimension),
            Set.of(),
            NamespacedId.parse("minecraft:plains"),
            Set.of()
        );
    }
}
