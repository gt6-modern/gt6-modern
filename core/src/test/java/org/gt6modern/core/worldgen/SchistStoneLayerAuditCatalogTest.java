// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.RgbaColor;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.material.ThermalProperties;
import org.junit.jupiter.api.Test;

class SchistStoneLayerAuditCatalogTest {

    @Test
    void locksPinnedLayerOrderAndCleanInstallHosts() {
        assertEquals(
            "3703e40308c8c030763fd6297dea8b210d2a77b1",
            SchistStoneLayerAuditCatalog.LEGACY_COMMIT
        );
        assertEquals(
            "src/main/java/gregtech/loaders/b/Loader_Worldgen.java",
            SchistStoneLayerAuditCatalog.LEGACY_FILE
        );
        assertEquals(
            "d83dc89de9505eea32ad299764ea09c5f025a60b",
            SchistStoneLayerAuditCatalog.MODERN_BASELINE_COMMIT
        );
        var entries = SchistStoneLayerAuditCatalog.entries();
        assertEquals(
            List.of(
                "gneiss_min",
                "gneiss_pfaa",
                "gneiss_ub",
                "gneiss_hbm",
                "pinkschist_pfaa",
                "grayschist_enhanced_biomes",
                "greenschist_ub",
                "greenschist_pfaa",
                "greenschist_primary",
                "blueschist_ub",
                "blueschist_min",
                "blueschist_primary"
            ),
            entries.stream().map(SchistStoneLayerAuditCatalog.LayerEntry::id).toList()
        );
        assertEquals(
            List.of(409, 410, 411, 412, 419, 421, 423, 424, 425, 429, 430, 431),
            entries.stream()
                .map(SchistStoneLayerAuditCatalog.LayerEntry::legacyLine)
                .toList()
        );
        assertEquals(
            List.of(
                "gneiss", "gneiss", "gneiss", "gneiss", "pinkschist", "grayschist",
                "greenschist", "greenschist", "greenschist",
                "blueschist", "blueschist", "blueschist"
            ),
            entries.stream().map(entry -> entry.material().value().path()).toList()
        );
        assertTrue(entries.subList(0, 6).stream().allMatch(entry ->
            entry.cleanInstallHost() == SchistStoneLayerAuditCatalog.CleanInstallHost.VANILLA_STONE
        ));
        assertTrue(entries.subList(6, 9).stream().allMatch(entry ->
            entry.cleanInstallHost()
                == SchistStoneLayerAuditCatalog.CleanInstallHost.LEGACY_SCHIST_GREEN
        ));
        assertTrue(entries.subList(9, 12).stream().allMatch(entry ->
            entry.cleanInstallHost()
                == SchistStoneLayerAuditCatalog.CleanInstallHost.LEGACY_SCHIST_BLUE
        ));
        assertEquals(
            List.of(
                SchistStoneLayerAuditCatalog.OptionalProvider.MIN,
                SchistStoneLayerAuditCatalog.OptionalProvider.PFAA,
                SchistStoneLayerAuditCatalog.OptionalProvider.UB,
                SchistStoneLayerAuditCatalog.OptionalProvider.HBM,
                SchistStoneLayerAuditCatalog.OptionalProvider.PFAA,
                SchistStoneLayerAuditCatalog.OptionalProvider.ENHANCED_BIOMES,
                SchistStoneLayerAuditCatalog.OptionalProvider.UB,
                SchistStoneLayerAuditCatalog.OptionalProvider.PFAA,
                SchistStoneLayerAuditCatalog.OptionalProvider.NONE,
                SchistStoneLayerAuditCatalog.OptionalProvider.UB,
                SchistStoneLayerAuditCatalog.OptionalProvider.MIN,
                SchistStoneLayerAuditCatalog.OptionalProvider.NONE
            ),
            entries.stream().map(SchistStoneLayerAuditCatalog.LayerEntry::optionalProvider).toList()
        );
    }

    @Test
    void locksAllEightInlineSitesAndExternalGates() {
        var sites = SchistStoneLayerAuditCatalog.entries().stream()
            .flatMap(entry -> entry.inlineSites().stream())
            .toList();
        assertEquals(
            List.of(
                "gneiss_graphite",
                "gneiss_asbestos",
                "gneiss_methane_hbm",
                "gneiss_uraninite_hbm",
                "greenschist_andradite",
                "greenschist_almandine",
                "blueschist_spessartine",
                "blueschist_pyrope"
            ),
            sites.stream().map(SchistStoneLayerAuditCatalog.InlineSite::id).toList()
        );
        assertEquals(
            List.of(413, 414, 415, 416, 426, 427, 432, 433),
            sites.stream().map(SchistStoneLayerAuditCatalog.InlineSite::legacyLine).toList()
        );
        assertEquals(
            List.of(
                "graphite", "asbestos", "methane", "uraninite",
                "andradite", "almandine", "spessartine", "pyrope"
            ),
            sites.stream().map(site -> site.material().value().path()).toList()
        );
        assertEquals(List.of(8, 8, 6, 16, 32, 32, 32, 32),
            sites.stream().map(SchistStoneLayerAuditCatalog.InlineSite::chanceDivisor).toList());
        assertEquals(List.of(0, 0, 0, 0, 8, 16, 8, 16),
            sites.stream().map(SchistStoneLayerAuditCatalog.InlineSite::legacyMinY).toList());
        assertEquals(List.of(64, 48, 48, 48, 40, 48, 40, 48),
            sites.stream().map(SchistStoneLayerAuditCatalog.InlineSite::legacyMaxY).toList());
        assertEquals(
            List.of("gneiss_methane_hbm", "gneiss_uraninite_hbm"),
            sites.stream()
                .filter(site -> site.gate() == SchistStoneLayerAuditCatalog.SiteGate.HBM_LOADED)
                .map(SchistStoneLayerAuditCatalog.InlineSite::id)
                .toList()
        );
        assertEquals(
            List.of("gneiss_asbestos", "gneiss_methane_hbm", "gneiss_uraninite_hbm"),
            sites.stream()
                .filter(SchistStoneLayerAuditCatalog.InlineSite::explicitForeignOreTarget)
                .map(SchistStoneLayerAuditCatalog.InlineSite::id)
                .toList()
        );
    }

    @Test
    void currentMainHasNoExecutableSchistLayerOrInlineSite() {
        var registry = StarterMaterials.createRegistry();
        var assessments = SchistStoneLayerAuditCatalog.assess(registry);
        var summary = SchistStoneLayerAuditCatalog.summarize(registry);

        assertEquals(12, summary.layerEntries());
        assertEquals(0, summary.interfaceDirections());
        assertEquals(8, summary.inlineSites());
        assertEquals(6, summary.cleanInstallInlineSites());
        assertEquals(2, summary.externalGatedInlineSites());
        assertEquals(7, summary.currentOreCarriers());
        assertEquals(0, summary.runtimeReadyLayers());
        assertEquals(0, summary.runtimeExecutableInlineSites());
        assertEquals(123, 48 + SchistStoneLayerAuditCatalog.GROUPED_LAYER_ADD_REMAINDER);
        assertEquals(
            40,
            9 + SchistStoneLayerAuditCatalog.GROUPED_INTERFACE_DIRECTION_REMAINDER
        );
        assertEquals(156, 71 + SchistStoneLayerAuditCatalog.GROUPED_INLINE_SITE_REMAINDER);
        assertEquals(63, SchistStoneLayerAuditCatalog.GROUPED_LAYER_ADD_REMAINDER - 12);
        assertEquals(77, SchistStoneLayerAuditCatalog.GROUPED_INLINE_SITE_REMAINDER - 8);
        assertEquals(6, assessments.stream().filter(assessment ->
            assessment.ruling()
                == SchistStoneLayerAuditCatalog.LayerRuling
                    .MODEL_UNSUPPORTED_MATERIAL_HOST_MISMATCH
        ).count());
        assertTrue(assessments.subList(0, 6).stream().noneMatch(
            SchistStoneLayerAuditCatalog.LayerAssessment::materialHostModelSupported
        ));
        assertEquals(6, assessments.stream().filter(assessment ->
            assessment.ruling()
                == SchistStoneLayerAuditCatalog.LayerRuling.DEFERRED_MATERIAL_AND_HOST
        ).count());
        assertTrue(assessments.stream().noneMatch(
            SchistStoneLayerAuditCatalog.LayerAssessment::runtimeReady
        ));

        var runtimeLayers = OverworldStoneLayers.layers();
        assertEquals(48, runtimeLayers.size());
        assertTrue(runtimeLayers.stream().noneMatch(layer ->
            List.of("gneiss", "pinkschist", "grayschist", "greenschist", "blueschist")
                .contains(layer.material().value().path())
        ));
    }

    @Test
    void vanillaStoneFallbackRemainsFailClosedAfterSemanticMaterialsRegister() {
        var registry = StarterMaterials.createRegistry();
        for (String id : List.of("gneiss", "pinkschist", "grayschist")) {
            registry.register(Material.simple(
                MaterialId.gt6Modern(id),
                new ThermalProperties(1000, 3000),
                new RgbaColor(1, 2, 3, 255),
                Set.of()
            ));
        }

        var assessments = SchistStoneLayerAuditCatalog.assess(registry);
        var vanillaFallbacks = assessments.subList(0, 6);
        assertTrue(vanillaFallbacks.stream().allMatch(
            SchistStoneLayerAuditCatalog.LayerAssessment::materialRegistered
        ));
        assertTrue(vanillaFallbacks.stream().allMatch(
            SchistStoneLayerAuditCatalog.LayerAssessment::hostReady
        ));
        assertTrue(vanillaFallbacks.stream().noneMatch(
            SchistStoneLayerAuditCatalog.LayerAssessment::materialHostModelSupported
        ));
        assertTrue(vanillaFallbacks.stream().allMatch(assessment ->
            assessment.ruling()
                == SchistStoneLayerAuditCatalog.LayerRuling
                    .MODEL_UNSUPPORTED_MATERIAL_HOST_MISMATCH
        ));
        assertTrue(vanillaFallbacks.stream().noneMatch(
            SchistStoneLayerAuditCatalog.LayerAssessment::runtimeReady
        ));
        assertTrue(vanillaFallbacks.stream()
            .flatMap(assessment -> assessment.inlineSites().stream())
            .noneMatch(site -> site.executableThroughParentLayer()));
        assertEquals(
            List.of("gneiss_methane_hbm", "gneiss_uraninite_hbm"),
            vanillaFallbacks.stream()
                .flatMap(assessment -> assessment.inlineSites().stream())
                .filter(site -> !site.cleanInstallEnabled())
                .map(site -> site.site().id())
                .toList()
        );
    }

    @Test
    void catalogValidationRejectsMalformedAndAmbiguousRows() {
        assertThrows(IllegalArgumentException.class, () ->
            new SchistStoneLayerAuditCatalog.InlineSite(
                "bad id",
                413,
                MaterialId.gt6Modern("graphite"),
                8,
                0,
                64,
                SchistStoneLayerAuditCatalog.SiteGate.CLEAN_INSTALL,
                false
            )
        );
        assertThrows(IllegalArgumentException.class, () ->
            new SchistStoneLayerAuditCatalog.InlineSite(
                "bad_range",
                413,
                MaterialId.gt6Modern("graphite"),
                8,
                65,
                64,
                SchistStoneLayerAuditCatalog.SiteGate.CLEAN_INSTALL,
                false
            )
        );

        var first = SchistStoneLayerAuditCatalog.entries().getFirst();
        assertThrows(IllegalArgumentException.class, () ->
            SchistStoneLayerAuditCatalog.validateCatalog(List.of(first, first))
        );
        assertFalse(first.cleanInstallHost().legacyIdentity().isBlank());
    }
}
