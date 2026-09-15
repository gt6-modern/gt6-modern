// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.worldgen.ChalkyStoneLayerRemainderCatalog.Ruling;
import org.junit.jupiter.api.Test;

/** Pinned-source and current-main oracles for Loader_Worldgen L270-L295. */
class ChalkyStoneLayerRemainderCatalogTest {

    @Test
    void layerCatalogLocksEveryAddLineOrderAndBatchRuling() {
        var layers = ChalkyStoneLayerRemainderCatalog.layers();
        assertEquals(
            List.of(273, 275, 276, 278, 279, 280, 281, 282, 283, 284, 288),
            layers.stream().map(ChalkyStoneLayerRemainderCatalog.LayerEntry::legacyLine).toList()
        );
        assertEquals(
            List.of(
                "marble_talc", "marble_chalk_ub", "marble_chalk_eb", "marble",
                "marble_rc", "marble_pr_exploration", "marble_bp", "marble_eb",
                "marble_pfaa", "marble_ub", "marble_primary"
            ),
            layers.stream().map(ChalkyStoneLayerRemainderCatalog.LayerEntry::layerId).toList()
        );
        assertEquals(3, countLayerRuling(Ruling.MIGRATED_BEFORE_BATCH));
        assertEquals(6, countLayerRuling(Ruling.MIGRATED_NOW));
        assertEquals(2, countLayerRuling(Ruling.DEFERRED_MATERIAL));
        assertTrue(layers.stream().allMatch(layer ->
            layer.fallbackStoneBlock().toString().equals("gt6modern:marble")
        ));
        assertTrue(layers.get(0).optionalHostExpression().contains("meta 14"));
        assertTrue(layers.get(8).optionalHostExpression().contains("strongCobble, meta 5"));
    }

    @Test
    void inlineCatalogLocksAllEightSitesAndMigratesDioptase() {
        var sites = ChalkyStoneLayerRemainderCatalog.inlineSites();
        assertEquals(
            List.of(285, 286, 289, 290, 291, 292, 293, 294),
            sites.stream().map(ChalkyStoneLayerRemainderCatalog.InlineSite::legacyLine).toList()
        );
        assertEquals(7, sites.stream().filter(site ->
            site.ruling() == Ruling.MIGRATED_BEFORE_BATCH
        ).count());
        assertEquals(1, sites.stream().filter(site ->
            site.ruling() == Ruling.MIGRATED_NOW
        ).count());
        assertEquals(0, sites.stream().filter(site ->
            site.ruling() == Ruling.DEFERRED_MATERIAL
        ).count());

        var dioptase = sites.get(1);
        assertEquals(MaterialId.gt6Modern("dioptase"), dioptase.material());
        assertEquals(64, dioptase.chanceDivisor());
        assertEquals(24, dioptase.legacyMinimumYInclusive());
        assertEquals(48, dioptase.legacyMaximumYInclusive());
        assertEquals(java.util.Set.of(StoneLayerBiomeGroup.MOUNTAINS), dioptase.biomes());
    }

    @Test
    void rulingsMatchTheCurrentMainRuntimeRegistryWithoutClosedBranchFacts() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        for (var layer : ChalkyStoneLayerRemainderCatalog.layers()) {
            boolean registered = registry.get(layer.material()).isPresent();
            assertEquals(layer.ruling() != Ruling.DEFERRED_MATERIAL, registered, layer.layerId());
        }
        for (var site : ChalkyStoneLayerRemainderCatalog.inlineSites()) {
            boolean registered = registry.get(site.material()).isPresent();
            assertEquals(site.ruling() != Ruling.DEFERRED_MATERIAL, registered, site.material().toString());
        }
        assertFalse(registry.get(MaterialId.gt6Modern("chalk")).isPresent());
        assertTrue(registry.get(MaterialId.gt6Modern("dioptase")).isPresent());
        assertTrue(registry.get(MaterialId.gt6Modern("talc")).isPresent());
        assertTrue(registry.get(MaterialId.gt6Modern("marble")).isPresent());
    }

    @Test
    void productSliceAddsOnlyTheSixReadyFallbackShares() {
        List<StoneLayerDefinition> layers = OverworldStoneLayers.layers();
        List<String> ids = layers.stream().map(StoneLayerDefinition::layerId).toList();
        assertTrue(ids.containsAll(List.of(
            "marble_talc", "marble_rc", "marble_pr_exploration",
            "marble_bp", "marble_eb", "marble_pfaa"
        )));
        assertFalse(ids.contains("marble_chalk_ub"));
        assertFalse(ids.contains("marble_chalk_eb"));

        StoneLayerDefinition talc = byId("marble_talc");
        assertEquals(MaterialId.gt6Modern("talc"), talc.material());
        assertEquals("gt6modern:marble", talc.stoneBlock().toString());
        assertFalse(talc.noDeep());
        assertTrue(talc.inlineSites().isEmpty());

        StoneLayerDefinition ub = byId("marble_ub");
        assertEquals(2, ub.inlineSites().size());
        assertEquals(MaterialId.gt6Modern("cassiterite"), ub.inlineSites().get(0).material());
        assertTrue(ub.inlineSites().stream().anyMatch(site ->
            site.material().equals(MaterialId.gt6Modern("dioptase"))
        ));
    }

    private static long countLayerRuling(Ruling ruling) {
        return ChalkyStoneLayerRemainderCatalog.layers().stream()
            .filter(layer -> layer.ruling() == ruling)
            .count();
    }

    private static StoneLayerDefinition byId(String id) {
        return OverworldStoneLayers.layers().stream()
            .filter(layer -> layer.layerId().equals(id))
            .findFirst()
            .orElseThrow();
    }
}
