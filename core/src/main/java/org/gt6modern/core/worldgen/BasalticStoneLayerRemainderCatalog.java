// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Objects;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G-SL-REM-BASALTIC-L209-253: deterministic audit catalog for the pinned
 * Basaltic/Komatiite/Kimberlite/Basalt legacy source slice.
 *
 * <p>The legacy constructors at {@code StoneLayer.java} L65-L93 use the GT6
 * host block whenever an optional external block is invalid. Consequently the
 * five Basalt registrations at Loader_Worldgen L232-L236 are live in a clean
 * install as five independent list shares, even though their external targets
 * are absent. The seven Komatiite/Gabbro/Kimberlite registrations remain
 * deferred because their GT6 fallback host or semantic material is not in the
 * current runtime registry.</p>
 */
public final class BasalticStoneLayerRemainderCatalog {
    /** Slice-local disposition of one legacy {@code LAYERS.add}. */
    public enum LayerDisposition {
        ALREADY_MIGRATED,
        MIGRATE_NOW,
        DEFERRED_HOST_OR_MATERIAL
    }

    /** Slice-local disposition of one inline {@code StoneLayerOres} site. */
    public enum SiteDisposition {
        ALREADY_MIGRATED,
        DEFERRED_WITH_HOST_LAYER,
        DEFERRED_MATERIAL
    }

    /** Exact audit row for one legacy {@code LAYERS.add}. */
    public record LayerAudit(
        int legacyLine,
        String layerId,
        String fallbackHost,
        String semanticMaterial,
        String optionalExternalTarget,
        int shareUnits,
        LayerDisposition disposition
    ) {
        public LayerAudit {
            Objects.requireNonNull(layerId, "layerId");
            Objects.requireNonNull(fallbackHost, "fallbackHost");
            Objects.requireNonNull(semanticMaterial, "semanticMaterial");
            Objects.requireNonNull(optionalExternalTarget, "optionalExternalTarget");
            Objects.requireNonNull(disposition, "disposition");
            if (legacyLine < 209 || legacyLine > 253 || shareUnits != 1) {
                throw new IllegalArgumentException("Invalid Basaltic layer audit row");
            }
        }
    }

    /** Exact audit row for one inline ore-site constructor. */
    public record InlineSiteAudit(
        int legacyLine,
        String materialPath,
        int chanceDivisor,
        int legacyMinimumY,
        int legacyMaximumY,
        String biomeGroup,
        String explicitExternalTarget,
        SiteDisposition disposition
    ) {
        public InlineSiteAudit {
            Objects.requireNonNull(materialPath, "materialPath");
            Objects.requireNonNull(biomeGroup, "biomeGroup");
            Objects.requireNonNull(explicitExternalTarget, "explicitExternalTarget");
            Objects.requireNonNull(disposition, "disposition");
            if (legacyLine < 209 || legacyLine > 253 || chanceDivisor < 1
                || legacyMinimumY > legacyMaximumY) {
                throw new IllegalArgumentException("Invalid Basaltic inline-site audit row");
            }
        }
    }

    private static final List<LayerAudit> LAYER_ADDS = List.of(
        layer(212, "komatiite_gabbro_ub", "komatiite", "gabbro",
            "MD.UB:igneousStone@12 / igneousCobblestone@4",
            LayerDisposition.DEFERRED_HOST_OR_MATERIAL),
        layer(213, "komatiite_gabbro_pfaa", "komatiite", "gabbro",
            "MD.PFAA:veryStrongStone@1 / veryStrongCobble@1",
            LayerDisposition.DEFERRED_HOST_OR_MATERIAL),
        layer(214, "komatiite_gabbro_eb", "komatiite", "gabbro",
            "MD.EB:enhancedbiomes.tile.stoneEB@11 / enhancedbiomes.tile.stoneCobbleEB@11",
            LayerDisposition.DEFERRED_HOST_OR_MATERIAL),
        layer(216, "komatiite_ub", "komatiite", "komatiite",
            "MD.UB:igneousStone@14 / igneousCobblestone@6",
            LayerDisposition.DEFERRED_HOST_OR_MATERIAL),
        layer(217, "komatiite_primary", "komatiite", "komatiite", "",
            LayerDisposition.DEFERRED_HOST_OR_MATERIAL),
        layer(224, "kimberlite_bare", "kimberlite", "kimberlite", "",
            LayerDisposition.DEFERRED_HOST_OR_MATERIAL),
        layer(225, "kimberlite_primary", "kimberlite", "kimberlite", "",
            LayerDisposition.DEFERRED_HOST_OR_MATERIAL),
        layer(231, "basalt", "basalt", "basalt", "MD.GaSu:basalt@0",
            LayerDisposition.ALREADY_MIGRATED),
        layer(232, "basalt_projectred_exploration", "basalt", "basalt",
            "MD.PR_EXPLORATION:projectred.exploration.stone@3 / "
                + "projectred.exploration.stone@2",
            LayerDisposition.MIGRATE_NOW),
        layer(233, "basalt_bluepower", "basalt", "basalt", "MD.BP:basalt@0",
            LayerDisposition.MIGRATE_NOW),
        layer(234, "basalt_pfaa_strong_1", "basalt", "basalt",
            "MD.PFAA:strongStone@1 / strongCobble@1", LayerDisposition.MIGRATE_NOW),
        layer(235, "basalt_min", "basalt", "basalt", "MD.MIN:basalt@0",
            LayerDisposition.MIGRATE_NOW),
        layer(236, "basalt_enhanced_biomes", "basalt", "basalt",
            "MD.EB:enhancedbiomes.tile.stoneEB@0 / enhancedbiomes.tile.stoneCobbleEB@0",
            LayerDisposition.MIGRATE_NOW),
        layer(237, "basalt_hbm", "basalt", "basalt",
            "MD.HBM:tile.basalt_smooth@0 / tile.basalt@0",
            LayerDisposition.ALREADY_MIGRATED),
        layer(242, "basalt_igneous_5", "basalt", "basalt",
            "MD.UB:igneousStone@13 / igneousCobblestone@5",
            LayerDisposition.ALREADY_MIGRATED),
        layer(247, "basalt_primary", "basalt", "basalt", "",
            LayerDisposition.ALREADY_MIGRATED)
    );

    private static final List<InlineSiteAudit> INLINE_SITES = List.of(
        site(218, "magnesium_carbonate", 16, 20, 50, "", "",
            SiteDisposition.DEFERRED_WITH_HOST_LAYER),
        site(219, "cinnabar", 12, 0, 32, "", "",
            SiteDisposition.DEFERRED_WITH_HOST_LAYER),
        site(220, "redstone", 8, 0, 30, "", "",
            SiteDisposition.DEFERRED_WITH_HOST_LAYER),
        site(221, "pyrite", 12, 0, 30, "", "",
            SiteDisposition.DEFERRED_WITH_HOST_LAYER),
        site(226, "diamond", 48, 0, 12, "", "",
            SiteDisposition.DEFERRED_WITH_HOST_LAYER),
        site(227, "spinel", 48, 24, 48, "MOUNTAINS", "",
            SiteDisposition.DEFERRED_MATERIAL),
        site(228, "balas_ruby", 48, 24, 48, "JUNGLE", "",
            SiteDisposition.DEFERRED_MATERIAL),
        site(238, "asbestos", 16, 16, 48, "", "MD.HBM:tile.basalt_asbestos",
            SiteDisposition.ALREADY_MIGRATED),
        site(239, "white_fluorite", 16, 0, 48, "", "MD.HBM:tile.basalt_fluorite",
            SiteDisposition.DEFERRED_MATERIAL),
        site(240, "sulfur", 8, 0, 32, "", "MD.HBM:tile.basalt_sulfur",
            SiteDisposition.ALREADY_MIGRATED),
        site(243, "bastnasite", 24, 24, 32, "", "",
            SiteDisposition.ALREADY_MIGRATED),
        site(244, "monazite", 32, 24, 32, "", "",
            SiteDisposition.ALREADY_MIGRATED),
        site(245, "pyrolusite", 8, 16, 48, "", "",
            SiteDisposition.ALREADY_MIGRATED),
        site(248, "peridot", 32, 0, 32, "", "",
            SiteDisposition.ALREADY_MIGRATED),
        site(249, "uvarovite", 32, 8, 40, "", "",
            SiteDisposition.ALREADY_MIGRATED),
        site(250, "grossular", 32, 16, 48, "", "",
            SiteDisposition.ALREADY_MIGRATED),
        site(251, "chromite", 8, 32, 64, "", "",
            SiteDisposition.ALREADY_MIGRATED)
    );

    private static final List<StoneLayerDefinition> READY_LAYER_DEFINITIONS = List.of(
        basaltDefinition("basalt_projectred_exploration"),
        basaltDefinition("basalt_bluepower"),
        basaltDefinition("basalt_pfaa_strong_1"),
        basaltDefinition("basalt_min"),
        basaltDefinition("basalt_enhanced_biomes")
    );

    private BasalticStoneLayerRemainderCatalog() {
    }

    public static List<LayerAudit> layerAdds() {
        return LAYER_ADDS;
    }

    public static List<InlineSiteAudit> inlineSites() {
        return INLINE_SITES;
    }

    /** Five independent L232-L236 frequency shares, in exact legacy order. */
    public static List<StoneLayerDefinition> readyLayerDefinitions() {
        return READY_LAYER_DEFINITIONS;
    }

    private static StoneLayerDefinition basaltDefinition(String layerId) {
        return new StoneLayerDefinition(
            layerId,
            MaterialId.gt6Modern("basalt"),
            NamespacedId.parse("gt6modern:basalt"),
            NamespacedId.parse("gt6modern:deepslate_basalt"),
            List.of(),
            false,
            true
        );
    }

    private static LayerAudit layer(
        int line,
        String id,
        String host,
        String material,
        String externalTarget,
        LayerDisposition disposition
    ) {
        return new LayerAudit(line, id, host, material, externalTarget, 1, disposition);
    }

    private static InlineSiteAudit site(
        int line,
        String material,
        int divisor,
        int minimumY,
        int maximumY,
        String biome,
        String externalTarget,
        SiteDisposition disposition
    ) {
        return new InlineSiteAudit(
            line,
            material,
            divisor,
            minimumY,
            maximumY,
            biome,
            externalTarget,
            disposition
        );
    }
}
