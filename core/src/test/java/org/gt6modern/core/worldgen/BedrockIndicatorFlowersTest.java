// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class BedrockIndicatorFlowersTest {
    @Test
    void locksEveryActiveLegacyPaletteMetaToOneStableModernIdentity() {
        assertEquals(List.of(
            "FLOWERS_A:0=gt6modern:bedrock_indicator_altered_andesite_buckwheat",
            "FLOWERS_A:1=gt6modern:bedrock_indicator_crosby_buckwheat",
            "FLOWERS_A:2=gt6modern:bedrock_indicator_alpine_catchfly",
            "FLOWERS_A:3=gt6modern:bedrock_indicator_viola_calaminaria",
            "FLOWERS_A:4=gt6modern:bedrock_indicator_thlaspi_lereschianum",
            "FLOWERS_A:5=gt6modern:bedrock_indicator_tufted_evening_primrose",
            "FLOWERS_A:6=gt6modern:bedrock_indicator_narcissus_sheldonia",
            "FLOWERS_A:7=gt6modern:bedrock_indicator_orechid",
            "FLOWERS_A:9=gt6modern:bedrock_indicator_vindicator_flower",
            "FLOWERS_B:0=gt6modern:bedrock_indicator_artemisia_tridentata",
            "FLOWERS_B:1=gt6modern:bedrock_indicator_atriplex_canescens",
            "FLOWERS_B:2=gt6modern:bedrock_indicator_desert_trumpet",
            "FLOWERS_B:3=gt6modern:bedrock_indicator_becium_homblei",
            "FLOWERS_B:4=gt6modern:bedrock_indicator_princes_plume",
            "FLOWERS_B:5=gt6modern:bedrock_indicator_thompsons_locoweed",
            "FLOWERS_B:6=gt6modern:bedrock_indicator_pandanus_candelabrum",
            "FLOWERS_B:7=gt6modern:bedrock_indicator_tungstus"
        ), BedrockIndicatorFlowers.definitions().stream()
            .map(definition -> definition.legacyIdentity().palette() + ":"
                + definition.legacyIdentity().meta() + "=" + definition.blockId())
            .toList());
        assertEquals(17, BedrockIndicatorFlowers.definitions().stream()
            .map(BedrockIndicatorFlower::blockId).collect(java.util.stream.Collectors.toSet())
            .size());
    }

    @Test
    void everyActiveDefinitionResolvesAndFlowerlessNetherEntriesStayAbsent() {
        OverworldBedrockOres.catalog().definitions().forEach(definition ->
            assertTrue(BedrockIndicatorFlowers.find(definition.indicatorFlower()).isPresent())
        );
        List<BedrockOreDefinition> nether = NetherBedrockOres.catalog().definitions();
        nether.subList(0, 33).forEach(definition ->
            assertTrue(BedrockIndicatorFlowers.find(definition.indicatorFlower()).isPresent())
        );
        nether.subList(33, nether.size()).forEach(definition ->
            assertTrue(BedrockIndicatorFlowers.find(definition.indicatorFlower()).isEmpty())
        );
    }

    @Test
    void probabilityWinnersAloneReachFlowerPlacement() {
        WorldgenPlacementScope overworld = WorldgenPlacementScope.dimensions(Set.of(
            NamespacedId.parse("minecraft:overworld")
        ));
        BedrockOreDefinition loser = definition(
            "loser", BedrockOreDefinition.IndicatorFlower.Palette.FLOWERS_A, 0,
            overworld
        );
        BedrockOreDefinition winner = definition(
            "winner", BedrockOreDefinition.IndicatorFlower.Palette.FLOWERS_B, 2,
            overworld
        );
        BedrockOreCatalog catalog = new BedrockOreCatalog(List.of(loser, winner));
        int[] rolls = {1, 0};
        int[] cursor = {0};
        List<BedrockOreDefinition> winners = catalog.roll(
            new WorldgenLocation(
                NamespacedId.parse("minecraft:overworld"),
                Set.of(), NamespacedId.parse("minecraft:plains"), Set.of()
            ),
            bound -> rolls[cursor[0]++]
        );

        RecordingAccess access = new RecordingAccess(true, true);
        winners.forEach(definition -> BedrockIndicatorFlowerPlacementPlanner.place(
            definition.indicatorFlower(), java.util.Optional.empty(), access, 0, 0, 320, 62,
            bound -> 0
        ));

        assertEquals(List.of("gt6modern:bedrock_indicator_desert_trumpet"),
            access.placed.stream().map(value -> value.split("@")[0]).distinct().toList());
        assertEquals(12, access.placed.size());
    }

    private static BedrockOreDefinition definition(
        String path,
        BedrockOreDefinition.IndicatorFlower.Palette palette,
        int meta,
        WorldgenPlacementScope placementScope
    ) {
        return new BedrockOreDefinition(
            NamespacedId.parse("gt6modern:test/" + path), true, 2,
            MaterialId.gt6Modern("copper"), true,
            new BedrockOreDefinition.IndicatorFlower(palette, meta),
            placementScope
        );
    }

    private static final class RecordingAccess
        implements BedrockIndicatorFlowerPlacementPlanner.Access {
        private final boolean replaceable;
        private final boolean supported;
        private final List<String> placed = new ArrayList<>();

        private RecordingAccess(boolean replaceable, boolean supported) {
            this.replaceable = replaceable;
            this.supported = supported;
        }

        @Override
        public boolean writableColumn(int x, int z) {
            return x >= 0 && x < 16 && z >= 0 && z < 16;
        }

        @Override
        public BedrockIndicatorFlowerPlacementPlanner.CellKind cell(int x, int y, int z) {
            return y == 62
                ? BedrockIndicatorFlowerPlacementPlanner.CellKind.OTHER_OPAQUE
                : BedrockIndicatorFlowerPlacementPlanner.CellKind.NON_OPAQUE;
        }

        @Override
        public boolean replaceable(int x, int y, int z) {
            return replaceable;
        }

        @Override
        public boolean flowerAttemptAllowed(int x, int y, int z) {
            return true;
        }

        @Override
        public boolean supports(BedrockIndicatorFlower flower, int x, int y, int z) {
            return supported;
        }

        @Override
        public void place(BedrockIndicatorFlower flower, int x, int y, int z) {
            placed.add(flower.blockId() + "@" + x + "," + y + "," + z);
        }

        @Override
        public boolean rockSurfaceSupported(int x, int y, int z) {
            return false;
        }

        @Override
        public boolean placeRock(MaterialId payload, int x, int y, int z) {
            throw new AssertionError("rock branch must stay disabled without a payload");
        }
    }
}
