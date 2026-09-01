// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

/** Locks the pinned Loader_Worldgen L209-L253 Basaltic remainder audit. */
class BasalticStoneLayerRemainderCatalogTest {

    @Test
    void allSixteenLayerAddsAreOrderedAndConserved() {
        List<BasalticStoneLayerRemainderCatalog.LayerAudit> adds =
            BasalticStoneLayerRemainderCatalog.layerAdds();
        assertEquals(16, adds.size());
        assertEquals(
            List.of(212, 213, 214, 216, 217, 224, 225, 231,
                232, 233, 234, 235, 236, 237, 242, 247),
            adds.stream().map(BasalticStoneLayerRemainderCatalog.LayerAudit::legacyLine).toList()
        );
        assertEquals(16, adds.stream().mapToInt(
            BasalticStoneLayerRemainderCatalog.LayerAudit::shareUnits
        ).sum());
        assertEquals(4, countLayers(
            BasalticStoneLayerRemainderCatalog.LayerDisposition.ALREADY_MIGRATED
        ));
        assertEquals(5, countLayers(
            BasalticStoneLayerRemainderCatalog.LayerDisposition.MIGRATE_NOW
        ));
        assertEquals(7, countLayers(
            BasalticStoneLayerRemainderCatalog.LayerDisposition.DEFERRED_HOST_OR_MATERIAL
        ));
    }

    @Test
    void fiveReadyFallbackSharesStaySeparateAndInLegacyOrder() {
        List<StoneLayerDefinition> ready =
            BasalticStoneLayerRemainderCatalog.readyLayerDefinitions();
        assertEquals(
            List.of(
                "basalt_projectred_exploration",
                "basalt_bluepower",
                "basalt_pfaa_strong_1",
                "basalt_min",
                "basalt_enhanced_biomes"
            ),
            ready.stream().map(StoneLayerDefinition::layerId).toList()
        );
        for (StoneLayerDefinition definition : ready) {
            assertEquals("gt6modern:basalt", definition.material().toString());
            assertEquals("gt6modern:basalt", definition.stoneBlock().toString());
            assertEquals("gt6modern:deepslate_basalt", definition.deepslateBlock().toString());
            assertEquals(List.of(), definition.inlineSites());
            assertFalse(definition.noDeep());
            assertTrue(definition.randomSmallGemEligible());
        }

        // StoneLayer.java L65-L93 selects aStoneGT whenever ST.invalid(aStone)
        // is true. Each L232-L236 row therefore contributes its own Basalt
        // share when the optional 1.7.10 external target is absent.
        List<BasalticStoneLayerRemainderCatalog.LayerAudit> migrateNow =
            BasalticStoneLayerRemainderCatalog.layerAdds().stream()
                .filter(row -> row.disposition()
                    == BasalticStoneLayerRemainderCatalog.LayerDisposition.MIGRATE_NOW)
                .toList();
        assertEquals(List.of(232, 233, 234, 235, 236),
            migrateNow.stream()
                .map(BasalticStoneLayerRemainderCatalog.LayerAudit::legacyLine)
                .toList());
        assertTrue(migrateNow.stream().allMatch(row -> !row.optionalExternalTarget().isEmpty()));
    }

    @Test
    void hostAndMaterialReadinessMatchesCurrentMain() {
        MaterialRegistry materials = StarterMaterials.createRegistry();
        assertTrue(has(materials, "basalt"));
        for (String missing : List.of(
            "gabbro", "komatiite", "kimberlite", "spinel", "balas_ruby"
        )) {
            assertFalse(has(materials, missing), () -> "unexpected ready material: " + missing);
        }
        for (String readySite : List.of(
            "magnesium_carbonate", "cinnabar", "redstone", "pyrite", "diamond", "white_fluorite"
        )) {
            assertTrue(has(materials, readySite), () -> "missing ready material: " + readySite);
        }
    }

    @Test
    void allSeventeenInlineSitesAreOrderedAndConserved() {
        List<BasalticStoneLayerRemainderCatalog.InlineSiteAudit> sites =
            BasalticStoneLayerRemainderCatalog.inlineSites();
        assertEquals(17, sites.size());
        assertEquals(
            List.of(218, 219, 220, 221, 226, 227, 228, 238, 239,
                240, 243, 244, 245, 248, 249, 250, 251),
            sites.stream()
                .map(BasalticStoneLayerRemainderCatalog.InlineSiteAudit::legacyLine)
                .toList()
        );
        assertEquals(10, countSites(
            BasalticStoneLayerRemainderCatalog.SiteDisposition.ALREADY_MIGRATED
        ));
        assertEquals(5, countSites(
            BasalticStoneLayerRemainderCatalog.SiteDisposition.DEFERRED_WITH_HOST_LAYER
        ));
        assertEquals(2, countSites(
            BasalticStoneLayerRemainderCatalog.SiteDisposition.DEFERRED_MATERIAL
        ));

        assertSite(sites.get(0), "magnesium_carbonate", 16, 20, 50, "", "");
        assertSite(sites.get(5), "spinel", 48, 24, 48, "MOUNTAINS", "");
        assertSite(sites.get(6), "balas_ruby", 48, 24, 48, "JUNGLE", "");
        assertSite(
            sites.get(7), "asbestos", 16, 16, 48, "", "MD.HBM:tile.basalt_asbestos"
        );
        assertSite(
            sites.get(8), "white_fluorite", 16, 0, 48, "", "MD.HBM:tile.basalt_fluorite"
        );
        assertSite(
            sites.get(9), "sulfur", 8, 0, 32, "", "MD.HBM:tile.basalt_sulfur"
        );
        assertSite(sites.get(16), "chromite", 8, 32, 64, "", "");
    }

    private static long countLayers(BasalticStoneLayerRemainderCatalog.LayerDisposition value) {
        return BasalticStoneLayerRemainderCatalog.layerAdds().stream()
            .filter(row -> row.disposition() == value)
            .count();
    }

    private static long countSites(BasalticStoneLayerRemainderCatalog.SiteDisposition value) {
        return BasalticStoneLayerRemainderCatalog.inlineSites().stream()
            .filter(row -> row.disposition() == value)
            .count();
    }

    private static boolean has(MaterialRegistry registry, String path) {
        return registry.get(MaterialId.gt6Modern(path)).isPresent();
    }

    private static void assertSite(
        BasalticStoneLayerRemainderCatalog.InlineSiteAudit site,
        String material,
        int divisor,
        int minimumY,
        int maximumY,
        String biome,
        String externalTarget
    ) {
        assertEquals(material, site.materialPath());
        assertEquals(divisor, site.chanceDivisor());
        assertEquals(minimumY, site.legacyMinimumY());
        assertEquals(maximumY, site.legacyMaximumY());
        assertEquals(biome, site.biomeGroup());
        assertEquals(externalTarget, site.explicitExternalTarget());
    }
}
