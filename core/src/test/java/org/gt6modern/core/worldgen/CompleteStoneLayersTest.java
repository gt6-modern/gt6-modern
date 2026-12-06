// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CompleteStoneLayers} (zero test references): the complete ordered
 * clean-install layer table from Loader_Worldgen L110-L472 (pinned 3703e403). A typo here silently
 * changes worldgen strata, so the table's count, identity uniqueness and derivation are pinned. */
class CompleteStoneLayersTest {
    private static final List<StoneLayerDefinition> LAYERS = CompleteStoneLayers.ordered();

    private static StoneLayerDefinition byId(String id) {
        return LAYERS.stream().filter(layer -> layer.layerId().equals(id)).findFirst()
                .orElseThrow(() -> new AssertionError("missing layer " + id));
    }

    @Test
    void orderedHasOneHundredTwentyThreeUniqueLayersWithPinnedEndpoints() {
        assertEquals(123, LAYERS.size());
        Set<String> ids = new HashSet<>();
        for (StoneLayerDefinition layer : LAYERS) {
            assertTrue(ids.add(layer.layerId()), "duplicate layer id " + layer.layerId());
        }
        assertEquals("stone_l110", LAYERS.getFirst().layerId());
        assertEquals("quartzite_l472", LAYERS.getLast().layerId());
    }

    @Test
    void everyLayerCarriesMaterialBlockAndOreTable() {
        for (StoneLayerDefinition layer : LAYERS) {
            assertNotNull(layer.material(), layer.layerId());
            assertNotNull(layer.stoneBlock(), layer.layerId());
            assertNotNull(layer.deepslateBlock(), layer.layerId());
            assertNotNull(layer.inlineSites(), layer.layerId());
            assertTrue(layer.randomSmallGemEligible(),
                    "migrated layer must keep the small-gem carrier: " + layer.layerId());
        }
    }

    @Test
    void deepslateBlockIsDerivedFromTheHostBlock() {
        for (StoneLayerDefinition layer : LAYERS) {
            NamespacedId stone = layer.stoneBlock();
            NamespacedId expectedDeep = stone.toString().equals("minecraft:stone")
                    ? NamespacedId.parse("minecraft:deepslate")
                    : new NamespacedId(stone.namespace(), "deepslate_" + stone.path());
            assertEquals(expectedDeep, layer.deepslateBlock(), layer.layerId());
        }
    }

    @Test
    void line133WiresItsInlineSitesAndMaterial() {
        StoneLayerDefinition line133 = byId("stone_l133");
        assertEquals(NamespacedId.parse("minecraft:stone"), line133.stoneBlock());
        assertEquals(NamespacedId.parse("minecraft:deepslate"), line133.deepslateBlock());
        assertEquals(new MaterialId(NamespacedId.parse("gt6modern:stone")), line133.material());
        assertEquals(CompleteStoneLayerSites.forSourceLine(133), line133.inlineSites());
        assertFalse(line133.inlineSites().isEmpty());
    }
}
