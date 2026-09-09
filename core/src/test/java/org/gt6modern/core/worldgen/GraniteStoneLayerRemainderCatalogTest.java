// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.worldgen.GraniteStoneLayerRemainderCatalog.HostStatus;
import org.gt6modern.core.worldgen.GraniteStoneLayerRemainderCatalog.MigrationStatus;
import org.gt6modern.core.worldgen.GraniteStoneLayerRemainderCatalog.SiteGate;
import org.junit.jupiter.api.Test;

/** Locks every registration and inline site in Loader_Worldgen L339-L382. */
class GraniteStoneLayerRemainderCatalogTest {

    @Test
    void catalogCoversAllElevenLayerAddsInSourceOrder() {
        var layers = GraniteStoneLayerRemainderCatalog.layers();
        assertEquals(GraniteStoneLayerRemainderCatalog.LEGACY_LAYER_ADD_TOTAL, layers.size());
        assertEquals(
            List.of(342, 343, 344, 357, 358, 359, 367, 369, 371, 373, 377),
            layers.stream().map(GraniteStoneLayerRemainderCatalog.LayerAudit::legacyLine).toList()
        );
        assertEquals(8, countLayers(MigrationStatus.MIGRATED_PREEXISTING));
        assertEquals(3, countLayers(MigrationStatus.MIGRATED_THIS_BATCH));
        assertEquals(0, countLayers(MigrationStatus.DEFERRED_MATERIAL));

        assertLayer(343, "granite_black_igneous_9", "granite_black",
            "UB:igneousStone@9/UB:igneousCobblestone@1", false,
            MigrationStatus.MIGRATED_THIS_BATCH);
        assertLayer(358, "granite_red_min_granite", "granite_red",
            "MIN:granite@0", false, MigrationStatus.MIGRATED_THIS_BATCH);
        assertLayer(369, "granite_kno3", "potassium_nitrate", "MIN:nitrate_ore@0", true,
            MigrationStatus.MIGRATED_THIS_BATCH);

        assertEquals(7, layers.stream()
            .filter(layer -> layer.hostStatus() == HostStatus.OPTIONAL_MOD_FALLBACK_MIGRATED)
            .count());
        assertEquals(4, layers.stream()
            .filter(layer -> layer.hostStatus() == HostStatus.GT6_OWNED)
            .count());
        assertEquals(GraniteStoneLayerRemainderCatalog.LEGACY_INLINE_SITE_TOTAL,
            layers.stream().mapToInt(GraniteStoneLayerRemainderCatalog.LayerAudit::inlineSiteCount)
                .sum());
        assertEquals(
            List.of(367, 369, 371),
            layers.stream()
                .filter(GraniteStoneLayerRemainderCatalog.LayerAudit::noDeep)
                .map(GraniteStoneLayerRemainderCatalog.LayerAudit::legacyLine)
                .toList()
        );
    }

    @Test
    void catalogCoversAllTwentyOneInlineSitesAndTheInvertedHbmGate() {
        var sites = GraniteStoneLayerRemainderCatalog.inlineSites();
        assertEquals(GraniteStoneLayerRemainderCatalog.LEGACY_INLINE_SITE_TOTAL, sites.size());
        assertEquals(
            List.of(
                345, 346, 347, 348, 349, 350, 351, 352, 353, 354,
                360, 361, 362, 363, 364, 374, 375, 378, 379, 380, 381
            ),
            sites.stream().map(GraniteStoneLayerRemainderCatalog.InlineSiteAudit::legacyLine)
                .toList()
        );
        assertEquals(19, sites.stream()
            .filter(site -> site.migrationStatus() == MigrationStatus.MIGRATED_PREEXISTING)
            .count());
        assertEquals(2, sites.stream()
            .filter(site -> site.migrationStatus() == MigrationStatus.MIGRATED_THIS_BATCH)
            .count());
        assertEquals(
            List.of(),
            sites.stream()
                .filter(site -> site.migrationStatus() == MigrationStatus.DEFERRED_MATERIAL)
                .map(GraniteStoneLayerRemainderCatalog.InlineSiteAudit::legacyLine)
                .toList()
        );
        assertEquals(
            List.of(362, 363, 364),
            sites.stream()
                .filter(site -> site.gate() == SiteGate.HBM_NOT_LOADED)
                .map(GraniteStoneLayerRemainderCatalog.InlineSiteAudit::legacyLine)
                .toList(),
            "legacy ternaries are inverted: these sites exist when HBM is absent"
        );
    }

    @Test
    void everyMigratedCatalogRowMatchesTheRuntimeLayerAndSiteTables() {
        Map<String, StoneLayerDefinition> runtime = OverworldStoneLayers.layers().stream()
            .collect(Collectors.toMap(StoneLayerDefinition::layerId, Function.identity()));

        for (var audit : GraniteStoneLayerRemainderCatalog.layers()) {
            if (audit.migrationStatus() == MigrationStatus.DEFERRED_MATERIAL) {
                assertTrue(audit.modernLayerId().isEmpty());
                continue;
            }
            StoneLayerDefinition definition = runtime.get(audit.modernLayerId());
            assertTrue(definition != null, () -> "missing runtime layer for L" + audit.legacyLine());
            assertEquals(audit.semanticMaterial(), definition.material());
            assertEquals(audit.fallbackFamily().value(), definition.stoneBlock());
            assertEquals(audit.noDeep(), definition.noDeep());

            var expectedSites = GraniteStoneLayerRemainderCatalog.inlineSites().stream()
                .filter(site -> site.ownerLayerId().equals(audit.modernLayerId()))
                .filter(site -> site.migrationStatus() != MigrationStatus.DEFERRED_MATERIAL)
                .toList();
            assertEquals(expectedSites.size(), definition.inlineSites().size());
            for (int index = 0; index < expectedSites.size(); index++) {
                var expected = expectedSites.get(index);
                var actual = definition.inlineSites().get(index);
                assertEquals(expected.material(), actual.material());
                assertEquals(expected.chanceDivisor(), actual.chanceDivisor());
                assertEquals(StoneLayerOreTables.remapMin(expected.legacyMinimumYInclusive()),
                    actual.minimumYInclusive());
                assertEquals(StoneLayerOreTables.remapMax(expected.legacyMaximumYInclusive()),
                    actual.maximumYInclusive());
                assertEquals(expected.biomes(), actual.biomes());
                assertTrue(actual.generateIndicators());
            }
        }
    }

    @Test
    void migratedRowsArePresentInTheCurrentMainMaterialRegistry() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        for (String path : List.of("potassium_nitrate", "phosphorite", "red_phosphorus")) {
            assertTrue(registry.get(MaterialId.gt6Modern(path)).isPresent(),
                () -> "migrated granite material is missing: " + path);
        }
    }

    @Test
    void globalStoneLayerAggregatesRemainConserved() {
        int migratedLayers = OverworldStoneLayers.layers().size();
        int migratedInterfaces = StoneLayerOreTables.INTERFACE_ENTRIES.size();
        int migratedInlineSites = OverworldStoneLayers.layers().stream()
            .mapToInt(layer -> layer.inlineSites().size())
            .sum();
        assertEquals(
            AndesiteStoneLayerRemainderCatalog.LEGACY_GLOBAL_LAYER_ADDS,
            migratedLayers
        );
        assertEquals(40, migratedInterfaces);
        // All 33 remaining source calls require absent optional providers.
        assertEquals(156, migratedInlineSites + 33);
    }

    private static long countLayers(MigrationStatus status) {
        return GraniteStoneLayerRemainderCatalog.layers().stream()
            .filter(layer -> layer.migrationStatus() == status)
            .count();
    }

    private static void assertLayer(
        int line,
        String layerId,
        String material,
        String host,
        boolean noDeep,
        MigrationStatus status
    ) {
        var layer = GraniteStoneLayerRemainderCatalog.layers().stream()
            .filter(candidate -> candidate.legacyLine() == line)
            .findFirst()
            .orElseThrow();
        assertEquals(layerId, layer.modernLayerId());
        assertEquals("gt6modern:" + material, layer.semanticMaterial().toString());
        assertEquals(host, layer.legacyHost());
        assertEquals(noDeep, layer.noDeep());
        assertEquals(status, layer.migrationStatus());
    }
}
